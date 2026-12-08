package ifce.sglif.backend.shared.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.TestcontainersConfiguration;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class SchemaMigrationIntegrationTest {

    @Autowired
    private Flyway flyway;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TransactionTemplate transactionTemplate;

    @Test
    void flywayAppliesV1ThroughV4AndCreatesAll17Tables() {
        var applied = flyway.info().applied();
        assertThat(applied).hasSize(4);
        assertThat(applied[0].getVersion().getVersion()).isEqualTo("1");
        assertThat(applied[1].getVersion().getVersion()).isEqualTo("2");
        assertThat(applied[2].getVersion().getVersion()).isEqualTo("3");
        assertThat(applied[3].getVersion().getVersion()).isEqualTo("4");

        Long seqTagSample = jdbcTemplate.queryForObject("SELECT nextval('seq_equipamento_tag_interna')", Long.class);
        assertThat(seqTagSample).isPositive();

        List<String> tables = jdbcTemplate.queryForList("""
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = 'public'
                  AND table_type = 'BASE TABLE'
                  AND table_name <> 'flyway_schema_history'
                ORDER BY table_name
                """, String.class);

        assertThat(tables).containsExactlyInAnyOrder(
                "usuario",
                "refresh_token",
                "token_primeiro_acesso",
                "laboratorio",
                "disciplina",
                "docente_laboratorio",
                "equipamento_ativo",
                "checklist_afericao",
                "checklist_item",
                "chamado",
                "chamado_protocolo_seq",
                "chamado_interacao",
                "ordem_servico",
                "ordem_servico_pausa",
                "peca_estoque",
                "baixa_peca",
                "log_auditoria");
    }

    @Test
    void usuarioEnforcesUniqueEmailCaseInsensitiveProfileCheckAndTokenVersion() {
        Long userId = insertUsuario("Alice Silva", "20260001", "alice.silva@ifce.edu.br", "DOCENTE");

        Long tokenVersion = jdbcTemplate.queryForObject(
                "SELECT token_version FROM usuario WHERE id_usuario = ?", Long.class, userId);
        assertThat(tokenVersion).isZero();

        assertThatThrownBy(() ->
                jdbcTemplate.update("UPDATE usuario SET token_version = -1 WHERE id_usuario = ?", userId))
                .isInstanceOf(DataAccessException.class);

        assertThatThrownBy(() ->
                insertUsuario("Alice Clone", "20260002", " ALICE.SILVA@IFCE.EDU.BR ", "DOCENTE"))
                .isInstanceOf(DataAccessException.class);

        assertThatThrownBy(() ->
                insertUsuario("Perfil Invalido", "20260003", "perfil.invalido@ifce.edu.br", "VISITANTE"))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void laboratorioAllowsInactiveAndActiveSameBlocoSalaButRejectsTwoActive() {
        jdbcTemplate.update("""
                INSERT INTO laboratorio (nome_identificacao, bloco, sala, status_laboratorio, excluido_em)
                VALUES ('Lab Antigo', 'Bloco Z', 'Sala 901', 'INATIVO', CURRENT_TIMESTAMP(3))
                """);

        Long activeId = insertLaboratorio("Lab Novo", "Bloco Z", "Sala 901");
        assertThat(activeId).isNotNull();

        assertThatThrownBy(() -> insertLaboratorio("Lab Conflito", " bloco z ", " sala 901 "))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void equipamentoEnforcesMandatoryIdentificationAndSupportsInativo() {
        Long labId = insertLaboratorio("Lab Hardware", "Bloco H", "Sala 101");

        Long patId = jdbcTemplate.queryForObject("""
                INSERT INTO equipamento_ativo (id_laboratorio, numero_patrimonio, categoria)
                VALUES (?, 'PAT-2026-001', 'Desktop')
                RETURNING id_equipamento
                """, Long.class, labId);
        assertThat(patId).isNotNull();

        Long tagId = jdbcTemplate.queryForObject("""
                INSERT INTO equipamento_ativo (id_laboratorio, tag_interna, categoria, status_operacional, excluido_em)
                VALUES (?, 'SGLIF-INT-001', 'Monitor', 'INATIVO', CURRENT_TIMESTAMP(3))
                RETURNING id_equipamento
                """, Long.class, labId);
        assertThat(tagId).isNotNull();

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO equipamento_ativo (id_laboratorio, numero_patrimonio, tag_interna, categoria)
                VALUES (?, NULL, '   ', 'Nobreak')
                """, labId))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void chamadoEnforcesNullableDocenteMovimentacaoCancelamentoAndSingleActiveAcesso() {
        Long docenteId = insertUsuario("Prof Marcos", "SIAPE-1001", "marcos.docente@ifce.edu.br", "DOCENTE");
        Long lab1 = insertLaboratorio("Lab Origem", "Bloco A", "Sala 10");
        Long lab2 = insertLaboratorio("Lab Destino", "Bloco B", "Sala 20");
        Long equipId = insertEquipamento(lab1, "PAT-CHM-001");

        Long manutencaoSemDocente = jdbcTemplate.queryForObject("""
                INSERT INTO chamado (protocolo, id_docente_presente, id_solicitante, id_lab_origem, id_equipamento, tipo_chamado, descricao_justificativa)
                VALUES ('CHM-20261207-001', NULL, ?, ?, ?, 'MANUTENCAO', 'Computador não liga')
                RETURNING id_chamado
                """, Long.class, docenteId, lab1, equipId);
        assertThat(manutencaoSemDocente).isNotNull();

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO chamado (protocolo, id_solicitante, id_lab_origem, id_lab_destino, id_equipamento, tipo_chamado, descricao_justificativa)
                VALUES ('CHM-20261207-002', ?, ?, ?, ?, 'MOVIMENTACAO', 'Destino igual origem')
                """, docenteId, lab1, lab1, equipId))
                .isInstanceOf(DataAccessException.class);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO chamado (protocolo, id_solicitante, id_lab_origem, id_lab_destino, id_equipamento, tipo_chamado, descricao_justificativa)
                VALUES ('CHM-20261207-003', ?, ?, ?, NULL, 'MOVIMENTACAO', 'Sem equipamento')
                """, docenteId, lab1, lab2))
                .isInstanceOf(DataAccessException.class);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO chamado (protocolo, id_solicitante, id_lab_origem, tipo_chamado, status_chamado, descricao_justificativa, motivo_cancelamento, data_fechamento)
                VALUES ('CHM-20261207-004', ?, ?, 'MANUTENCAO', 'CANCELADO', 'Teste', '  ', CURRENT_TIMESTAMP(3))
                """, docenteId, lab1))
                .isInstanceOf(DataAccessException.class);

        jdbcTemplate.update("""
                INSERT INTO chamado (protocolo, id_solicitante, id_lab_origem, tipo_chamado, descricao_justificativa)
                VALUES ('CHM-20261207-005', ?, ?, 'SOLICITACAO_ACESSO', 'Projeto pesquisa')
                """, docenteId, lab2);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO chamado (protocolo, id_solicitante, id_lab_origem, tipo_chamado, descricao_justificativa)
                VALUES ('CHM-20261207-006', ?, ?, 'SOLICITACAO_ACESSO', 'Duplicado')
                """, docenteId, lab2))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void ordemServicoEnforcesPauseCoherenceAndMandatoryDiagnosticoOnFinalize() {
        Long tecnicoId = insertUsuario("Tec Carlos", "SIAPE-2001", "carlos.tec@ifce.edu.br", "TECNICO");
        Long labId = insertLaboratorio("Lab OS", "Bloco C", "Sala 301");
        Long chamadoId = jdbcTemplate.queryForObject("""
                INSERT INTO chamado (protocolo, id_solicitante, id_lab_origem, tipo_chamado, status_chamado, descricao_justificativa)
                VALUES ('CHM-20261207-010', ?, ?, 'MANUTENCAO', 'EM_ATENDIMENTO', 'Fonte queimada')
                RETURNING id_chamado
                """, Long.class, tecnicoId, labId);

        Long osId = jdbcTemplate.queryForObject("""
                INSERT INTO ordem_servico (id_chamado, id_tecnico, status_reparo)
                VALUES (?, ?, 'EM_REPARO')
                RETURNING id_os
                """, Long.class, chamadoId, tecnicoId);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                UPDATE ordem_servico
                SET status_reparo = 'AGUARDANDO_PECA', pausa_iniciada_em = NULL
                WHERE id_os = ?
                """, osId))
                .isInstanceOf(DataAccessException.class);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                UPDATE ordem_servico
                SET status_reparo = 'FINALIZADO', diagnostico_tecnico = '   ', data_fim = CURRENT_TIMESTAMP(3)
                WHERE id_os = ?
                """, osId))
                .isInstanceOf(DataAccessException.class);

        assertThatThrownBy(() -> jdbcTemplate.update("""
                INSERT INTO baixa_peca (id_os, descricao_peca, quantidade)
                VALUES (?, 'Fonte ATX 500W', 0)
                """, osId))
                .isInstanceOf(DataAccessException.class);

        jdbcTemplate.update("""
                UPDATE ordem_servico
                SET status_reparo = 'FINALIZADO',
                    diagnostico_tecnico = 'Substituída fonte de alimentação 500W.',
                    data_fim = ?
                WHERE id_os = ?
                """, Timestamp.from(Instant.now()), osId);
    }

    @Test
    void logAuditoriaRejectsUpdateAndDelete() {
        Long userId = insertUsuario("Admin Audit", "SIAPE-3001", "admin.audit@ifce.edu.br", "ADMINISTRADOR");
        Long logId = jdbcTemplate.queryForObject("""
                INSERT INTO log_auditoria (id_usuario, acao_realizada, entidade_afetada, id_registro_afetado, ip_origem)
                VALUES (?, 'LOGIN', 'USUARIO', ?, '127.0.0.1')
                RETURNING id_log
                """, Long.class, userId, userId);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "UPDATE log_auditoria SET acao_realizada = 'TAMPERED' WHERE id_log = ?", logId))
                .isInstanceOf(DataAccessException.class);

        assertThatThrownBy(() -> jdbcTemplate.update(
                "DELETE FROM log_auditoria WHERE id_log = ?", logId))
                .isInstanceOf(DataAccessException.class);
    }

    @Test
    void sglifAppRoleHasNoDeleteAndAppendOnlyAuditIncludingRefreshToken() {
        Long seedUserId = insertUsuario("Seed App Role", "SIAPE-4001", "seed.approle@ifce.edu.br", "ALUNO");

        jdbcTemplate.execute("""
                DO $$
                BEGIN
                    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'sglif_app') THEN
                        CREATE ROLE sglif_app NOLOGIN;
                    END IF;
                    REVOKE ALL ON ALL TABLES IN SCHEMA public FROM sglif_app;
                    GRANT SELECT, INSERT, UPDATE ON
                        usuario, refresh_token, laboratorio, disciplina, docente_laboratorio,
                        equipamento_ativo, checklist_afericao, checklist_item,
                        chamado, chamado_protocolo_seq, chamado_interacao,
                        ordem_servico, ordem_servico_pausa, peca_estoque, baixa_peca
                    TO sglif_app;
                    GRANT SELECT, INSERT ON log_auditoria TO sglif_app;
                    GRANT USAGE, SELECT ON ALL SEQUENCES IN SCHEMA public TO sglif_app;
                END $$;
                """);

        // Operações permitidas para sglif_app (incluindo refresh_token sem DELETE)
        transactionTemplate.executeWithoutResult(status -> {
            status.setRollbackOnly();
            jdbcTemplate.execute("SET LOCAL ROLE sglif_app");
            Long createdId = jdbcTemplate.queryForObject("""
                    INSERT INTO usuario (nome_completo, matricula_siape, email_institucional, senha_hash, perfil_acesso)
                    VALUES ('Aluno Runtime', '20269991', 'aluno.runtime@ifce.edu.br', '$2a$10$hash', 'ALUNO')
                    RETURNING id_usuario
                    """, Long.class);
            jdbcTemplate.update(
                    "UPDATE usuario SET nome_completo = 'Aluno Runtime Editado' WHERE id_usuario = ?",
                    createdId);
            Long tokenId = jdbcTemplate.queryForObject("""
                    INSERT INTO refresh_token (id_usuario, token_hash, expira_em, ip_origem)
                    VALUES (?, '0123456789abcdef0123456789abcdef0123456789abcdef0123456789abcdef', ?, '127.0.0.1')
                    RETURNING id_refresh_token
                    """, Long.class, createdId, Timestamp.from(Instant.now().plus(7, ChronoUnit.DAYS)));
            jdbcTemplate.update(
                    "UPDATE refresh_token SET revogado_em = CURRENT_TIMESTAMP(3) WHERE id_refresh_token = ?",
                    tokenId);
            jdbcTemplate.update("""
                    INSERT INTO log_auditoria (id_usuario, acao_realizada, entidade_afetada, id_registro_afetado)
                    VALUES (?, 'INSERT', 'USUARIO', ?)
                    """, createdId, createdId);
            Long seqValApp = jdbcTemplate.queryForObject("SELECT nextval('seq_equipamento_tag_interna')", Long.class);
            assertThat(seqValApp).isPositive();
        });

        // DELETE em usuario, refresh_token e equipamento_ativo bloqueado para sglif_app
        Long labAppId = insertLaboratorio("Lab Role Check", "BL-RL", "101");
        Long eqAppId = insertEquipamento(labAppId, "PAT-ROLE-01");
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            jdbcTemplate.execute("SET LOCAL ROLE sglif_app");
            jdbcTemplate.update("DELETE FROM equipamento_ativo WHERE id_equipamento = ?", eqAppId);
        })).isInstanceOf(DataAccessException.class);
        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            jdbcTemplate.execute("SET LOCAL ROLE sglif_app");
            jdbcTemplate.update("DELETE FROM usuario WHERE id_usuario = ?", seedUserId);
        })).isInstanceOf(DataAccessException.class);

        Long refreshId = jdbcTemplate.queryForObject("""
                INSERT INTO refresh_token (id_usuario, token_hash, expira_em)
                VALUES (?, 'abcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcdefabcd', ?)
                RETURNING id_refresh_token
                """, Long.class, seedUserId, Timestamp.from(Instant.now().plus(7, ChronoUnit.DAYS)));

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            jdbcTemplate.execute("SET LOCAL ROLE sglif_app");
            jdbcTemplate.update("DELETE FROM refresh_token WHERE id_refresh_token = ?", refreshId);
        })).isInstanceOf(DataAccessException.class);

        // UPDATE e DELETE em log_auditoria bloqueados para sglif_app
        Long auditId = jdbcTemplate.queryForObject("""
                INSERT INTO log_auditoria (id_usuario, acao_realizada, entidade_afetada, id_registro_afetado)
                VALUES (?, 'LOGIN', 'USUARIO', ?)
                RETURNING id_log
                """, Long.class, seedUserId, seedUserId);

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            jdbcTemplate.execute("SET LOCAL ROLE sglif_app");
            jdbcTemplate.update("UPDATE log_auditoria SET acao_realizada = 'X' WHERE id_log = ?", auditId);
        })).isInstanceOf(DataAccessException.class);

        assertThatThrownBy(() -> transactionTemplate.executeWithoutResult(status -> {
            jdbcTemplate.execute("SET LOCAL ROLE sglif_app");
            jdbcTemplate.update("DELETE FROM log_auditoria WHERE id_log = ?", auditId);
        })).isInstanceOf(DataAccessException.class);
    }

    private Long insertUsuario(String nome, String matricula, String email, String perfil) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO usuario (nome_completo, matricula_siape, email_institucional, senha_hash, perfil_acesso)
                VALUES (?, ?, ?, '$2a$10$placeholderhashvalue', ?)
                RETURNING id_usuario
                """, Long.class, nome, matricula, email, perfil);
    }

    private Long insertLaboratorio(String nome, String bloco, String sala) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO laboratorio (nome_identificacao, bloco, sala)
                VALUES (?, ?, ?)
                RETURNING id_laboratorio
                """, Long.class, nome, bloco, sala);
    }

    private Long insertEquipamento(Long labId, String patrimonio) {
        return jdbcTemplate.queryForObject("""
                INSERT INTO equipamento_ativo (id_laboratorio, numero_patrimonio, categoria)
                VALUES (?, ?, 'Desktop')
                RETURNING id_equipamento
                """, Long.class, labId, patrimonio);
    }
}
