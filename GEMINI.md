# GEMINI.md — Instruções do Backend SGLIF

Siga rigorosamente [AGENTS.md](./AGENTS.md) e [../AGENTS.md](../AGENTS.md).

## Regras Rápidas
- Toda alteração deve estar vinculada a uma `spec.md` aprovada em `../specs/`.
- Respeite as 4 camadas DDD (`domain`, `application`, `infrastructure`, `interfaces`) por módulo em `src/main/java/ifce/sglif/backend/`.
- Antes de escrever código Spring Boot, JPA/Hibernate, Flyway, Segurança ou Testcontainers, consulte as skills em `../.agents/skills/` (`domain-driven-design`, `clean-architecture`, `java-springboot`, `java-hibernate-jpa`, `jpa-patterns`, `springboot-security`, `313-frameworks-spring-db-migrations-flyway`, `java-testcontainers`) e a skill global `supabase-postgres-best-practices` para SQL/PostgreSQL.
- Nunca altere o schema fora de `src/main/resources/db/migration/V*.sql`.
