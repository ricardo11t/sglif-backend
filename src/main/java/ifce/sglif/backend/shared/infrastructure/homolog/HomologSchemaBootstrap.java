package ifce.sglif.backend.shared.infrastructure.homolog;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Initializes the isolated PostgreSQL {@code homolog} schema via Flyway and populates
 * realistic fictional data idempotently so homologation never touches production data.
 */
@Component
@Order(1)
public class HomologSchemaBootstrap implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(HomologSchemaBootstrap.class);

    private final HomologProperties properties;
    private final DataSource dataSource;
    private final JdbcTemplate jdbcTemplate;
    private final PasswordEncoder passwordEncoder;
    private final String flywayUrl;
    private final String flywayUser;
    private final String flywayPassword;
    private final String appDbUser;

    public HomologSchemaBootstrap(
            HomologProperties properties,
            DataSource dataSource,
            JdbcTemplate jdbcTemplate,
            PasswordEncoder passwordEncoder,
            @Value("${spring.flyway.url:}") String flywayUrl,
            @Value("${spring.flyway.user:}") String flywayUser,
            @Value("${spring.flyway.password:}") String flywayPassword,
            @Value("${APP_DB_USER:sglif_app}") String appDbUser) {
        this.properties = properties;
        this.dataSource = dataSource;
        this.jdbcTemplate = jdbcTemplate;
        this.passwordEncoder = passwordEncoder;
        this.flywayUrl = flywayUrl;
        this.flywayUser = flywayUser;
        this.flywayPassword = flywayPassword;
        this.appDbUser = appDbUser;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!properties.isConfigured()) {
            return;
        }
        migrateHomologSchema();
        seedHomologDataIfEmpty();
    }

    private void migrateHomologSchema() throws Exception {
        boolean useMigratorCredentials = flywayUrl != null && !flywayUrl.isBlank()
                && flywayUser != null && !flywayUser.isBlank();

        if (useMigratorCredentials) {
            try (Connection conn = DriverManager.getConnection(flywayUrl, flywayUser, flywayPassword);
                 Statement st = conn.createStatement()) {
                st.execute("CREATE SCHEMA IF NOT EXISTS homolog");
            }
            Flyway.configure()
                    .dataSource(flywayUrl, flywayUser, flywayPassword)
                    .schemas(HomologSchemaAwareDataSource.HOMOLOG_SCHEMA)
                    .defaultSchema(HomologSchemaAwareDataSource.HOMOLOG_SCHEMA)
                    .locations("classpath:db/migration")
                    .validateOnMigrate(true)
                    .cleanDisabled(true)
                    .load()
                    .migrate();
            grantAppRolePrivilegesOnHomolog(flywayUrl, flywayUser, flywayPassword);
        } else {
            try (Connection conn = dataSource.getConnection();
                 Statement st = conn.createStatement()) {
                st.execute("CREATE SCHEMA IF NOT EXISTS homolog");
            }
            Flyway.configure()
                    .dataSource(dataSource)
                    .schemas(HomologSchemaAwareDataSource.HOMOLOG_SCHEMA)
                    .defaultSchema(HomologSchemaAwareDataSource.HOMOLOG_SCHEMA)
                    .locations("classpath:db/migration")
                    .validateOnMigrate(true)
                    .cleanDisabled(true)
                    .load()
                    .migrate();
        }
        log.info("[SGLIF-HOMOLOG] Schema 'homolog' migrado com sucesso.");
    }

    private void grantAppRolePrivilegesOnHomolog(String url, String user, String password) throws Exception {
        if (appDbUser == null || !appDbUser.matches("[a-zA-Z0-9_]+")) {
            return;
        }
        try (Connection conn = DriverManager.getConnection(url, user, password);
             PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM pg_roles WHERE rolname = ?")) {
            ps.setString(1, appDbUser);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) {
                    return;
                }
            }
            try (Statement st = conn.createStatement()) {
                st.execute("GRANT USAGE ON SCHEMA public TO " + appDbUser);
                st.execute("GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA public TO " + appDbUser);
                st.execute("GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO " + appDbUser);
                st.execute("REVOKE UPDATE, DELETE ON public.log_auditoria FROM " + appDbUser);
                st.execute("GRANT SELECT, INSERT ON public.log_auditoria TO " + appDbUser);

                st.execute("GRANT USAGE ON SCHEMA homolog TO " + appDbUser);
                st.execute("GRANT SELECT, INSERT, UPDATE ON ALL TABLES IN SCHEMA homolog TO " + appDbUser);
                st.execute("GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA homolog TO " + appDbUser);
                st.execute("REVOKE UPDATE, DELETE ON homolog.log_auditoria FROM " + appDbUser);
                st.execute("GRANT SELECT, INSERT ON homolog.log_auditoria TO " + appDbUser);
            }
        }
    }

    private void seedHomologDataIfEmpty() {
        HomologContextHolder.runInHomolog(() -> {
            Integer existingUsers = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM usuario", Integer.class);
            if (existingUsers != null && existingUsers > 0) {
                log.info("[SGLIF-HOMOLOG] Seed fictício já presente ({} usuários).", existingUsers);
                return;
            }

            log.info("[SGLIF-HOMOLOG] Populando dados fictícios de homologação...");
            String senhaPadrao = passwordEncoder.encode("Homolog@2026");
            OffsetDateTime agora = OffsetDateTime.ofInstant(Instant.now(), ZoneOffset.UTC);

            // 1. Usuários (todos os perfis + 1 INATIVO para testar Primeiro Acesso)
            Long adminId = inserirUsuario("Coordenação Lab IFCE (Homolog)", "SIAPE-HMG-01", "admin.homolog@ifce.edu.br", senhaPadrao, "ADMINISTRADOR", "ATIVO", agora);
            Long doc1Id = inserirUsuario("Prof. Carlos Eduardo Lima", "SIAPE-HMG-101", "carlos.lima@ifce.edu.br", senhaPadrao, "DOCENTE", "ATIVO", agora);
            Long doc2Id = inserirUsuario("Profa. Mariana Nogueira", "SIAPE-HMG-102", "mariana.nogueira@ifce.edu.br", senhaPadrao, "DOCENTE", "ATIVO", agora);
            Long doc3Id = inserirUsuario("Prof. Rafael Vasconcelos", "SIAPE-HMG-103", "rafael.vasconcelos@ifce.edu.br", senhaPadrao, "DOCENTE", "ATIVO", agora);
            Long tec1Id = inserirUsuario("Lucas Andrade (Técnico TI)", "SIAPE-HMG-201", "lucas.andrade@ifce.edu.br", senhaPadrao, "TECNICO", "ATIVO", agora);
            Long tec2Id = inserirUsuario("Beatriz Ferreira (Técnica Redes)", "SIAPE-HMG-202", "beatriz.ferreira@ifce.edu.br", senhaPadrao, "TECNICO", "ATIVO", agora);
            Long aluno1Id = inserirUsuario("João Pedro Alencar", "2026101001", "joao.alencar@aluno.ifce.edu.br", senhaPadrao, "ALUNO", "ATIVO", agora);
            Long aluno2Id = inserirUsuario("Ana Clara Sampaio", "2026101002", "ana.sampaio@aluno.ifce.edu.br", senhaPadrao, "ALUNO", "ATIVO", agora);
            inserirUsuario("Gabriel Mendes (Primeiro Acesso)", "2026999", "primeiro.acesso@ifce.edu.br", senhaPadrao, "DOCENTE", "INATIVO", agora);

            // 2. Laboratórios em 3 blocos (incluindo 1 interditado UC09-E1 e 1 em manutenção parcial)
            Long lab1Id = inserirLaboratorio("Lab. Desenvolvimento de Software I", "Bloco A", "A-101", "Ciência da Computação", 32, "ATIVO", null, agora);
            Long lab2Id = inserirLaboratorio("Lab. Redes e Segurança", "Bloco A", "A-204", "Telemática", 28, "ATIVO", null, agora);
            Long lab3Id = inserirLaboratorio("Lab. Sistemas Embarcados", "Bloco B", "B-102", "Engenharia de Computação", 24, "ATIVO", null, agora);
            Long lab4Id = inserirLaboratorio("Lab. Automação Industrial", "Bloco B", "B-205", "Mecatrônica", 20, "ATIVO", null, agora);
            Long lab5Id = inserirLaboratorio("Lab. Banco de Dados e IA", "Bloco C", "C-108", "Sistemas de Informação", 36, "ATIVO", null, agora);
            Long lab6Id = inserirLaboratorio("Lab. Eletrônica Analógica (Reforma)", "Bloco C", "C-210", "Eletrotécnica", 24, "INATIVO", LocalDate.now().plusDays(14), agora);

            // 3. Vínculos Docentes
            inserirVinculo(doc1Id, lab1Id, "DISCIPLINA", null, null, agora);
            inserirVinculo(doc1Id, lab5Id, "DISCIPLINA", null, null, agora);
            inserirVinculo(doc2Id, lab2Id, "DISCIPLINA", null, null, agora);
            inserirVinculo(doc3Id, lab3Id, "DISCIPLINA", null, null, agora);
            inserirVinculo(doc2Id, lab1Id, "SOLICITACAO_TEMPORARIA", LocalDate.now().minusDays(2), LocalDate.now().plusDays(10), agora);

            // 4. Equipamentos (Operacionais, Com Defeito, Em Manutenção)
            Long eq1 = inserirEquipamento(lab1Id, "PAT-HMG-1001", null, "Desktop", "Dell OptiPlex 7010", "OPERACIONAL", agora);
            Long eq2 = inserirEquipamento(lab1Id, "PAT-HMG-1002", null, "Desktop", "Dell OptiPlex 7010", "OPERACIONAL", agora);
            Long eq3 = inserirEquipamento(lab1Id, "PAT-HMG-1003", null, "Projetor", "Epson PowerLite L210", "OPERACIONAL", agora);
            Long eq4 = inserirEquipamento(lab1Id, "PAT-HMG-1004", null, "Switch", "Cisco Catalyst 2960", "OPERACIONAL", agora);

            Long eq5 = inserirEquipamento(lab2Id, "PAT-HMG-2001", null, "Switch", "MikroTik CRS328", "OPERACIONAL", agora);
            Long eq6 = inserirEquipamento(lab2Id, "PAT-HMG-2002", null, "Roteador", "Cisco ISR 4321", "EM_MANUTENCAO", agora);
            Long eq7 = inserirEquipamento(lab2Id, "PAT-HMG-2003", null, "Desktop", "Lenovo ThinkCentre M75", "COM_DEFEITO", agora);
            Long eq8 = inserirEquipamento(lab2Id, "PAT-HMG-2004", null, "Desktop", "Lenovo ThinkCentre M75", "OPERACIONAL", agora);

            Long eq9 = inserirEquipamento(lab3Id, "PAT-HMG-3001", null, "Osciloscópio", "Tektronix TBS1102C", "OPERACIONAL", agora);
            Long eq10 = inserirEquipamento(lab3Id, "PAT-HMG-3002", null, "Fonte DC", "Minipa MPL-3305M", "EM_MANUTENCAO", agora);
            Long eq11 = inserirEquipamento(lab3Id, "PAT-HMG-3003", null, "Estação de Solda", "Hikari HK-936B", "OPERACIONAL", agora);

            Long eq12 = inserirEquipamento(lab4Id, "PAT-HMG-4001", null, "CLP", "Siemens S7-1200", "OPERACIONAL", agora);
            Long eq13 = inserirEquipamento(lab4Id, "PAT-HMG-4002", null, "Desktop", "HP ProDesk 400", "COM_DEFEITO", agora);

            Long eq14 = inserirEquipamento(lab5Id, "PAT-HMG-5001", null, "Workstation GPU", "Dell Precision 5860", "OPERACIONAL", agora);
            Long eq15 = inserirEquipamento(lab5Id, "PAT-HMG-5002", null, "Workstation GPU", "Dell Precision 5860", "OPERACIONAL", agora);
            inserirEquipamento(lab5Id, "PAT-HMG-5003", null, "Projetor", "BenQ MH560", "OPERACIONAL", agora);
            inserirEquipamento(lab6Id, "PAT-HMG-6001", null, "Osciloscópio", "Rigol DS1054Z", "OPERACIONAL", agora);

            // 5. Checklist de exemplo no Lab 1
            Long chkId = jdbcTemplate.queryForObject("""
                    INSERT INTO checklist_afericao (id_laboratorio, id_responsavel, observacoes_gerais, data_hora_checklist)
                    VALUES (?, ?, 'Vistoria semanal de rotina — laboratório pronto para aulas.', ?)
                    RETURNING id_checklist
                    """, Long.class, lab1Id, doc1Id, agora.minusDays(2));
            jdbcTemplate.update("""
                    INSERT INTO checklist_item (id_checklist, id_equipamento, status_avaliado, observacao_tecnica)
                    VALUES (?, ?, 'OPERACIONAL', NULL), (?, ?, 'OPERACIONAL', NULL), (?, ?, 'OPERACIONAL', NULL)
                    """, chkId, eq1, chkId, eq2, chkId, eq3);

            // 6. Chamados históricos + abertos + OS com pausas e peças (alimenta Dashboard UC10)
            List<Object[]> seedChamados = List.of(
                    new Object[]{"CHM-HMG-001", "HARDWARE", doc1Id, null, tec1Id, lab1Id, eq1, "MANUTENCAO", "ALTA", "CONCLUIDO", "Fonte ATX queimada na bancada 01.", 26, 20, 4800, 1200},
                    new Object[]{"CHM-HMG-002", "REDE_INTERNET", doc2Id, null, tec2Id, lab2Id, eq5, "MANUTENCAO", "CRITICA", "CONCLUIDO", "Perda de pacotes nas portas 12-16 do switch.", 22, 15, 7200, 1800},
                    new Object[]{"CHM-HMG-003", "SOFTWARE", aluno1Id, doc1Id, tec1Id, lab1Id, eq2, "MANUTENCAO", "MEDIA", "CONCLUIDO", "Reinstalação do JDK 25 e Docker Desktop.", 19, 25, 3600, 0},
                    new Object[]{"CHM-HMG-004", "HARDWARE", doc3Id, null, tec1Id, lab3Id, eq9, "MANUTENCAO", "ALTA", "CONCLUIDO", "Calibração de canal 2 do osciloscópio.", 16, 30, 9000, 2400},
                    new Object[]{"CHM-HMG-005", "ELETRICA_INFRA", doc3Id, null, tec2Id, lab4Id, eq12, "MANUTENCAO", "CRITICA", "CONCLUIDO", "Disjuntor da bancada de CLPs desarmando.", 12, 18, 10800, 3600},
                    new Object[]{"CHM-HMG-006", "SOFTWARE", doc1Id, null, tec1Id, lab5Id, eq14, "MANUTENCAO", "MEDIA", "CONCLUIDO", "Atualização de driver CUDA na workstation.", 9, 22, 5400, 600},
                    new Object[]{"CHM-HMG-007", "HARDWARE", aluno2Id, doc2Id, tec2Id, lab2Id, eq8, "MANUTENCAO", "BAIXA", "CONCLUIDO", "Substituição de teclado e mouse USB.", 6, 40, 2700, 0},
                    new Object[]{"CHM-HMG-008", "REDE_INTERNET", doc1Id, null, tec2Id, lab5Id, eq15, "MANUTENCAO", "ALTA", "CONCLUIDO", "Configuração de VLAN de pesquisa.", 4, 15, 4200, 900},
                    new Object[]{"CHM-HMG-009", "HARDWARE", doc2Id, null, tec2Id, lab2Id, eq6, "MANUTENCAO", "CRITICA", "EM_ATENDIMENTO", "Roteador Cisco sem boot após queda de energia.", 3, 20, 0, 0},
                    new Object[]{"CHM-HMG-010", "HARDWARE", doc3Id, null, tec1Id, lab3Id, eq10, "MANUTENCAO", "ALTA", "EM_ATENDIMENTO", "Fonte DC apresentando oscilação de tensão.", 2, 25, 0, 0},
                    new Object[]{"CHM-HMG-011", "SOFTWARE", aluno1Id, doc1Id, null, lab2Id, eq7, "MANUTENCAO", "MEDIA", "ABERTO", "Estação não carrega sistema operacional.", 1, 0, 0, 0},
                    new Object[]{"CHM-HMG-012", "HARDWARE", doc3Id, null, null, lab4Id, eq13, "MANUTENCAO", "ALTA", "ABERTO", "Monitor piscando e perdendo sinal HDMI.", 1, 0, 0, 0},
                    new Object[]{"CHM-HMG-013", "OUTROS", aluno2Id, doc2Id, tec1Id, lab1Id, eq3, "MANUTENCAO", "BAIXA", "AGUARDANDO_INFORMACAO", "Controle remoto do projetor sem pilhas.", 2, 35, 0, 0}
            );

            for (Object[] c : seedChamados) {
                int diasAtras = (int) c[11];
                int triagemMin = (int) c[12];
                int duracaoSec = (int) c[13];
                int pausaSec = (int) c[14];
                String status = (String) c[9];

                OffsetDateTime abertura = agora.minusDays(diasAtras).minusHours(4);
                OffsetDateTime triagem = triagemMin > 0 ? abertura.plusMinutes(triagemMin) : null;
                OffsetDateTime fechamento = "CONCLUIDO".equals(status) ? abertura.plusSeconds(duracaoSec + 1800L) : null;

                Long chId = jdbcTemplate.queryForObject("""
                        INSERT INTO chamado (
                            protocolo, categoria_problema, id_solicitante, id_docente_presente,
                            id_tecnico_atribuido, id_lab_origem, id_equipamento, tipo_chamado,
                            prioridade, status_chamado, descricao_justificativa,
                            data_abertura, data_triagem, data_fechamento, atualizado_em
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                        RETURNING id_chamado
                        """,
                        Long.class,
                        c[0], c[1], c[2], c[3], c[4], c[5], c[6], c[7], c[8], status, c[10],
                        abertura, triagem, fechamento, fechamento != null ? fechamento : agora);

                if ("CONCLUIDO".equals(status)) {
                    Long osId = jdbcTemplate.queryForObject("""
                            INSERT INTO ordem_servico (
                                id_chamado, id_tecnico, diagnostico_tecnico, status_reparo,
                                data_inicio, pausa_iniciada_em, tempo_pausado_segundos, data_fim, atualizado_em
                            ) VALUES (?, ?, 'Diagnóstico concluído e equipamento testado em bancada.', 'FINALIZADO', ?, NULL, ?, ?, ?)
                            RETURNING id_os
                            """,
                            Long.class, chId, c[4], triagem, pausaSec, fechamento, fechamento);

                    if (pausaSec > 0) {
                        jdbcTemplate.update("""
                                INSERT INTO baixa_peca (id_os, descricao_peca, quantidade, data_baixa)
                                VALUES (?, 'Fonte / Componente de Reposição', 1, ?)
                                """, osId, fechamento.minusMinutes(15));
                    }
                } else if ("EM_ATENDIMENTO".equals(status)) {
                    jdbcTemplate.update("""
                            INSERT INTO ordem_servico (
                                id_chamado, id_tecnico, diagnostico_tecnico, status_reparo,
                                data_inicio, pausa_iniciada_em, tempo_pausado_segundos, data_fim, atualizado_em
                            ) VALUES (?, ?, 'Em análise técnica na bancada de manutenção.', 'EM_REPARO', ?, NULL, 0, NULL, ?)
                            """, chId, c[4], triagem, agora);
                }
            }

            // 7. Solicitação Extra de Acesso (UC04) pendente para revisão do Admin
            jdbcTemplate.update("""
                    INSERT INTO chamado (
                        protocolo, categoria_problema, id_solicitante, id_lab_origem,
                        tipo_chamado, prioridade, status_chamado, descricao_justificativa,
                        periodo_acesso_inicio, periodo_acesso_fim, data_abertura, atualizado_em
                    ) VALUES (
                        'SOL-HMG-001', 'OUTROS', ?, ?, 'SOLICITACAO_ACESSO', 'MEDIA', 'ABERTO',
                        'Aula prática extra de preparação para maratona de programação.',
                        ?, ?, ?, ?
                    )
                    """, doc3Id, lab5Id, LocalDate.now().plusDays(1), LocalDate.now().plusDays(15), agora.minusHours(5), agora);

            // 8. Log de auditoria inicial
            jdbcTemplate.update("""
                    INSERT INTO log_auditoria (id_usuario, acao_realizada, entidade_afetada, id_registro_afetado, detalhes_json, ip_origem, timestamp_exato)
                    VALUES (?, 'CREATE', 'HOMOLOG_SEED', ?, '{"evento":"SEED_HOMOLOGACAO_INICIAL"}'::jsonb, '127.0.0.1', ?)
                    """, adminId, adminId, agora);

            log.info("[SGLIF-HOMOLOG] Dados fictícios de homologação populados com sucesso.");
        });
    }

    private Long inserirUsuario(
            String nome, String matricula, String email, String senhaHash,
            String perfil, String status, OffsetDateTime agora) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO usuario (
                    nome_completo, matricula_siape, email_institucional, senha_hash,
                    perfil_acesso, status_conta, data_cadastro, atualizado_em, token_version
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, 0)
                RETURNING id_usuario
                """, Long.class, nome, matricula, email, senhaHash, perfil, status, agora, agora);
    }

    private Long inserirLaboratorio(
            String nome, String bloco, String sala, String curso, int capacidade,
            String status, LocalDate previsaoRetorno, OffsetDateTime agora) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO laboratorio (
                    nome_identificacao, bloco, sala, curso, capacidade_alunos,
                    status_laboratorio, previsao_retorno, data_cadastro, atualizado_em
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id_laboratorio
                """, Long.class, nome, bloco, sala, curso, capacidade, status, previsaoRetorno, agora, agora);
    }

    private void inserirVinculo(
            Long idDocente, Long idLab, String tipo, LocalDate inicio, LocalDate fim, OffsetDateTime agora) {
        jdbcTemplate.update("""
                INSERT INTO docente_laboratorio (
                    id_docente, id_laboratorio, tipo_vinculo, data_inicio_acesso, data_fim_acesso, data_vinculo
                ) VALUES (?, ?, ?, ?, ?, ?)
                """, idDocente, idLab, tipo, inicio, fim, agora);
    }

    private Long inserirEquipamento(
            Long idLab, String patrimonio, String tagInterna, String categoria,
            String modelo, String status, OffsetDateTime agora) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO equipamento_ativo (
                    id_laboratorio, numero_patrimonio, tag_interna, categoria,
                    fabricante_modelo, status_operacional, data_cadastro, atualizado_em
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                RETURNING id_equipamento
                """, Long.class, idLab, patrimonio, tagInterna, categoria, modelo, status, agora, agora);
    }
}
