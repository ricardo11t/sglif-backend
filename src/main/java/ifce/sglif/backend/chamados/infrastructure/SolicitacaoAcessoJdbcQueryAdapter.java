package ifce.sglif.backend.chamados.infrastructure;

import ifce.sglif.backend.chamados.domain.SolicitacaoAcessoQueryPort;
import ifce.sglif.backend.chamados.domain.SolicitacaoAcessoView;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.shared.domain.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class SolicitacaoAcessoJdbcQueryAdapter implements SolicitacaoAcessoQueryPort {

    private static final String BASE_SELECT = """
            SELECT c.id_chamado,
                   c.protocolo,
                   c.status_chamado,
                   c.id_solicitante,
                   u.nome_completo AS solicitante_nome,
                   u.matricula_siape AS solicitante_matricula,
                   u.email_institucional AS solicitante_email,
                   c.id_lab_origem AS id_laboratorio,
                   l.nome_identificacao AS laboratorio_nome,
                   l.bloco AS laboratorio_bloco,
                   l.sala AS laboratorio_sala,
                   c.periodo_acesso_inicio,
                   c.periodo_acesso_fim,
                   c.descricao_justificativa,
                   c.motivo_cancelamento,
                   c.data_abertura,
                   c.data_fechamento,
                   c.atualizado_em
            FROM chamado c
            JOIN usuario u ON u.id_usuario = c.id_solicitante
            JOIN laboratorio l ON l.id_laboratorio = c.id_lab_origem
            """;

    private final JdbcClient jdbcClient;

    public SolicitacaoAcessoJdbcQueryAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public PageResult<SolicitacaoAcessoView> listarPaginado(
            StatusChamado statusChamado,
            Long idLaboratorio,
            Long somenteSolicitanteId,
            String busca,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE c.tipo_chamado = 'SOLICITACAO_ACESSO' ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (statusChamado != null) {
            where.append(" AND c.status_chamado = :statusChamado ");
            params.put("statusChamado", statusChamado.name());
        }
        if (idLaboratorio != null) {
            where.append(" AND c.id_lab_origem = :idLaboratorio ");
            params.put("idLaboratorio", idLaboratorio);
        }
        if (somenteSolicitanteId != null) {
            where.append(" AND c.id_solicitante = :somenteSolicitanteId ");
            params.put("somenteSolicitanteId", somenteSolicitanteId);
        }
        if (busca != null && !busca.isBlank()) {
            where.append("""
                     AND (LOWER(c.protocolo) LIKE :busca
                          OR LOWER(u.nome_completo) LIKE :busca
                          OR LOWER(l.nome_identificacao) LIKE :busca
                          OR LOWER(c.descricao_justificativa) LIKE :busca)
                    """);
            params.put("busca", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }

        String countSql = """
                SELECT COUNT(*)
                FROM chamado c
                JOIN usuario u ON u.id_usuario = c.id_solicitante
                JOIN laboratorio l ON l.id_laboratorio = c.id_lab_origem
                """ + where;

        long totalElements = jdbcClient.sql(countSql)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String listSql = BASE_SELECT + where + """
                ORDER BY CASE c.status_chamado
                             WHEN 'ABERTO' THEN 0
                             WHEN 'EM_ATENDIMENTO' THEN 1
                             WHEN 'AGUARDANDO_INFORMACAO' THEN 2
                             WHEN 'CONCLUIDO' THEN 3
                             ELSE 4
                         END,
                         c.data_abertura DESC,
                         c.id_chamado DESC
                LIMIT :limit OFFSET :offset
                """;

        List<SolicitacaoAcessoView> content = jdbcClient.sql(listSql)
                .params(pageParams)
                .query((rs, rowNum) -> mapView(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    @Override
    public Optional<SolicitacaoAcessoView> buscarPorId(Long idChamado) {
        if (idChamado == null) {
            return Optional.empty();
        }
        return jdbcClient.sql(BASE_SELECT + " WHERE c.id_chamado = :idChamado AND c.tipo_chamado = 'SOLICITACAO_ACESSO' ")
                .param("idChamado", idChamado)
                .query((rs, rowNum) -> mapView(rs))
                .optional();
    }

    private SolicitacaoAcessoView mapView(ResultSet rs) throws SQLException {
        return new SolicitacaoAcessoView(
                rs.getLong("id_chamado"),
                rs.getString("protocolo"),
                StatusChamado.valueOf(rs.getString("status_chamado")),
                rs.getLong("id_solicitante"),
                rs.getString("solicitante_nome"),
                rs.getString("solicitante_matricula"),
                rs.getString("solicitante_email"),
                rs.getLong("id_laboratorio"),
                rs.getString("laboratorio_nome"),
                rs.getString("laboratorio_bloco"),
                rs.getString("laboratorio_sala"),
                rs.getObject("periodo_acesso_inicio", LocalDate.class),
                rs.getObject("periodo_acesso_fim", LocalDate.class),
                rs.getString("descricao_justificativa"),
                rs.getString("motivo_cancelamento"),
                toInstant(rs, "data_abertura"),
                toInstant(rs, "data_fechamento"),
                toInstant(rs, "atualizado_em"));
    }

    private Instant toInstant(ResultSet rs, String col) throws SQLException {
        OffsetDateTime odt = rs.getObject(col, OffsetDateTime.class);
        return odt != null ? odt.toInstant() : null;
    }
}
