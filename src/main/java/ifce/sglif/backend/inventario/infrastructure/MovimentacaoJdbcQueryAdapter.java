package ifce.sglif.backend.inventario.infrastructure;

import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.inventario.domain.MovimentacaoQueryPort;
import ifce.sglif.backend.inventario.domain.MovimentacaoView;
import ifce.sglif.backend.shared.domain.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class MovimentacaoJdbcQueryAdapter implements MovimentacaoQueryPort {

    private static final String BASE_SELECT = """
            SELECT c.id_chamado,
                   c.protocolo,
                   c.status_chamado,
                   c.id_equipamento,
                   e.numero_patrimonio,
                   e.tag_interna,
                   e.categoria AS categoria_equipamento,
                   c.id_lab_origem,
                   lo.nome_identificacao AS lab_origem_nome,
                   lo.bloco AS lab_origem_bloco,
                   lo.sala AS lab_origem_sala,
                   c.id_lab_destino,
                   ld.nome_identificacao AS lab_destino_nome,
                   ld.bloco AS lab_destino_bloco,
                   ld.sala AS lab_destino_sala,
                   c.id_solicitante,
                   u.nome_completo AS solicitante_nome,
                   c.descricao_justificativa,
                   c.motivo_cancelamento,
                   c.data_abertura,
                   c.data_fechamento,
                   c.atualizado_em
            FROM chamado c
            JOIN equipamento_ativo e ON e.id_equipamento = c.id_equipamento
            JOIN laboratorio lo ON lo.id_laboratorio = c.id_lab_origem
            JOIN laboratorio ld ON ld.id_laboratorio = c.id_lab_destino
            JOIN usuario u ON u.id_usuario = c.id_solicitante
            """;

    private final JdbcClient jdbcClient;

    public MovimentacaoJdbcQueryAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public PageResult<MovimentacaoView> listarPaginado(
            StatusChamado statusChamado,
            Long idLabOrigem,
            Long idLabDestino,
            Long idEquipamento,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE c.tipo_chamado = 'MOVIMENTACAO' ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (statusChamado != null) {
            where.append(" AND c.status_chamado = :statusChamado ");
            params.put("statusChamado", statusChamado.name());
        }
        if (idLabOrigem != null) {
            where.append(" AND c.id_lab_origem = :idLabOrigem ");
            params.put("idLabOrigem", idLabOrigem);
        }
        if (idLabDestino != null) {
            where.append(" AND c.id_lab_destino = :idLabDestino ");
            params.put("idLabDestino", idLabDestino);
        }
        if (idEquipamento != null) {
            where.append(" AND c.id_equipamento = :idEquipamento ");
            params.put("idEquipamento", idEquipamento);
        }

        long totalElements = jdbcClient.sql("SELECT COUNT(*) FROM chamado c " + where)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String sql = BASE_SELECT + where + """
                ORDER BY c.data_abertura DESC, c.id_chamado DESC
                LIMIT :limit OFFSET :offset
                """;

        List<MovimentacaoView> content = jdbcClient.sql(sql)
                .params(pageParams)
                .query((rs, rowNum) -> mapView(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    @Override
    public Optional<MovimentacaoView> buscarPorChamadoId(Long idChamado) {
        if (idChamado == null) {
            return Optional.empty();
        }
        return jdbcClient.sql(BASE_SELECT + " WHERE c.id_chamado = :idChamado AND c.tipo_chamado = 'MOVIMENTACAO' ")
                .param("idChamado", idChamado)
                .query((rs, rowNum) -> mapView(rs))
                .optional();
    }

    private MovimentacaoView mapView(ResultSet rs) throws SQLException {
        OffsetDateTime dataAbertura = rs.getObject("data_abertura", OffsetDateTime.class);
        OffsetDateTime dataFechamento = rs.getObject("data_fechamento", OffsetDateTime.class);
        OffsetDateTime atualizadoEm = rs.getObject("atualizado_em", OffsetDateTime.class);
        return new MovimentacaoView(
                rs.getLong("id_chamado"),
                rs.getString("protocolo"),
                StatusChamado.valueOf(rs.getString("status_chamado")),
                rs.getLong("id_equipamento"),
                rs.getString("numero_patrimonio"),
                rs.getString("tag_interna"),
                rs.getString("categoria_equipamento"),
                rs.getLong("id_lab_origem"),
                rs.getString("lab_origem_nome"),
                rs.getString("lab_origem_bloco"),
                rs.getString("lab_origem_sala"),
                rs.getLong("id_lab_destino"),
                rs.getString("lab_destino_nome"),
                rs.getString("lab_destino_bloco"),
                rs.getString("lab_destino_sala"),
                rs.getLong("id_solicitante"),
                rs.getString("solicitante_nome"),
                rs.getString("descricao_justificativa"),
                rs.getString("motivo_cancelamento"),
                dataAbertura != null ? dataAbertura.toInstant() : null,
                dataFechamento != null ? dataFechamento.toInstant() : null,
                atualizadoEm != null ? atualizadoEm.toInstant() : null);
    }
}
