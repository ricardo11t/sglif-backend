# AGENTS.md — Regras de Arquitetura do Backend SGLIF (DDD)

Este documento complementa `../AGENTS.md` e define as regras **invioláveis** para todo código em `backend/`.

## 1. Stack e Estrutura Base
- **Linguagem & Framework:** Java 25, Spring Boot 4.1.3, Maven (`./mvnw`), Hibernate ORM 7 / Spring Data JPA, Flyway, PostgreSQL 17, Spring Security + OAuth2 Resource Server (JWT), Lombok, Testcontainers 2.x.
- **Pacote Raiz:** `ifce.sglif.backend`
- **Bounded Contexts / Módulos:** `auth`, `auditoria`, `usuarios`, `laboratorios`, `inventario`, `checklists`, `chamados`, `ordensservico`, `dashboard`, `portalpublico` e kernel compartilhado `shared`.

## 2. Arquitetura Obrigatória: Domain-Driven Design (DDD) em 4 Camadas
Todo módulo deve ser organizado estritamente nas 4 camadas abaixo:
```text
ifce.sglif.backend.<modulo>/
├── domain/          # Entidades ricas, Aggregates, VOs, Enums, Domain Services, Events, Exceções, Repository Ports
├── application/     # Use Cases / Application Services, Commands, Queries, DTOs de aplicação, @Transactional
├── infrastructure/  # Persistence Adapters (JPA/JDBC/Projeções), Entidades JPA, Mappers, Security/AOP/Events
└── interfaces/      # @RestController, Request/Response DTOs, @RestControllerAdvice (RFC 9457), OpenAPI
```
- **Regra de Dependência (Inviolável):** `interfaces → application → domain ← infrastructure`.
- **`domain/` (Puro):**
  - **PROIBIDO** importar `org.springframework.web.*`, `jakarta.servlet.*`, DTOs HTTP, controllers ou detalhes de serialização JSON.
  - **PROIBIDO** usar anotações JPA diretamente como modelo anêmico que vaza infraestrutura sem necessidade; manter invariantes e regras de negócio dentro de entidades/agregados e Value Objects. (Se adotado modelo separado JPA ↔ Domínio, o mapper vive em `infrastructure`; caso um projeto evolua com cuidado, jamais acoplar `domain` ao ciclo HTTP.)
- **`application/`:** Orquestra casos de uso, define fronteiras `@Transactional`, valida regras transversais e dispara eventos de domínio/aplicação. Nunca implementa transições de estado que pertencem ao agregado.
- **`infrastructure/`:** Implementa interfaces de repositório do `domain`, contém entidades/repositórios Spring Data JPA, projeções DTO nativas/JPQL, configuração Spring Security/JWT/RBAC, aspecto AOP de `log_auditoria` e migrations Flyway (`src/main/resources/db/migration`).
- **`interfaces/`:** Expõe endpoints REST (`/api/v1/...`), valida payloads com Bean Validation (`@Valid`), traduz exceções de domínio/segurança para RFC 9457 `ProblemDetail` (HTTP `400`, `401`, `403`, `404`, `409`, `422`) e documenta contratos OpenAPI.

## 3. Máquinas de Estado Encapsuladas no Domínio (DE-01 a DE-05)
As transições abaixo devem existir como métodos explícitos nas entidades de domínio, lançando exceções de domínio em transições inválidas:
- **`Chamado` (DE-01):** `ABERTO → EM_ATENDIMENTO | AGUARDANDO_INFORMACAO | CANCELADO`; `EM_ATENDIMENTO → AGUARDANDO_INFORMACAO | CONCLUIDO | CANCELADO`; `AGUARDANDO_INFORMACAO → EM_ATENDIMENTO | CANCELADO`. Cancelamento exige motivo não vazio; conclusão exige OS `FINALIZADA` (manutenção) ou confirmação de recebimento (movimentação).
- **`Equipamento` (DE-02):** `OPERACIONAL ↔ COM_DEFEITO`; `OPERACIONAL → EM_TRANSFERENCIA → OPERACIONAL`; `COM_DEFEITO → EM_MANUTENCAO → OPERACIONAL`; baixa lógica para `INATIVO` permitida para `ADMINISTRADOR` apenas quando status `!= EM_MANUTENCAO`. Bloquear movimentação se `EM_MANUTENCAO` ou com OS aberta (`UC06-E2`).
- **`OrdemServico` (DE-03):** `EM_REPARO ↔ AGUARDANDO_PECA`; `EM_REPARO → FINALIZADO`. Entrada em `AGUARDANDO_PECA` pausa contagem de MTTR; retorno para `EM_REPARO` acumula duração da pausa e retoma MTTR; `FINALIZADO` exige `diagnostico_tecnico` preenchido (`UC08-E2`) e aciona em cascata `Equipamento -> OPERACIONAL` e `Chamado -> CONCLUIDO`.
- **`Usuario` (DE-04):** `ATIVO ↔ INATIVO` (apenas `ADMINISTRADOR`). Usuário `INATIVO` tem login, refresh e novos vínculos bloqueados (`UC00-E2`, `UC03-E1`).
- **`Laboratorio` (DE-05):** `ATIVO ↔ INATIVO`. Reativação para `ATIVO` valida ausência de outro laboratório ativo com mesmo `(bloco, sala)` (`RF-04`, `UC02-E1`).

## 4. Persistência, Hibernate 7, Flyway e PostgreSQL
- `spring.jpa.hibernate.ddl-auto: validate` e `spring.jpa.open-in-view: false` obrigatórios.
- Todas as associações `@ManyToOne` / `@OneToMany` devem usar `FetchType.LAZY`.
- **Proibido** `@Data`, `@ToString` sem exclude de associações ou `@EqualsAndHashCode` padrão do Lombok em `@Entity`.
- Enums persistidos como `VARCHAR` + `CHECK` no PostgreSQL com `@Enumerated(EnumType.STRING)` (nunca `ORDINAL`).
- Listagens paginadas, Portal Público (`UC09`) e Dashboard (`UC10`/`RNF-01`) devem usar **projeções DTO diretas (JPQL ou SQL nativo)** — proibido carregar grafos completos ou gerar queries N+1.
- Soft delete obrigatório (`RNF-04`) e auditoria automática via AOP (`RF-11`, `RF-22`) capturando `id_usuario`, `acao_realizada`, `entidade_afetada`, `id_registro_afetado`, `timestamp_exato` (ms) e `ip_origem`.

## 5. Segurança RBAC e Testes Obrigatórios
- Endpoints protegidos devem aplicar RBAC explícito (`ADMINISTRADOR`, `DOCENTE`, `TECNICO`, `ALUNO`) retornando HTTP `403` para perfil não autorizado e `401` para não autenticado (`RNF-02`).
- Toda nova feature exige:
  1. Testes unitários puros das regras e máquinas de estado de `domain/` (JUnit 5 + AssertJ).
  2. Testes de integração com `@Import(TestcontainersConfiguration.class)` (PostgreSQL 17 real) cobrindo persistência/Flyway e matriz de segurança RBAC (`RNF-02`).
