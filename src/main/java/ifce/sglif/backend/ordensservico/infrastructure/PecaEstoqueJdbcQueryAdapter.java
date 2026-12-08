package ifce.sglif.backend.ordensservico.infrastructure;

import ifce.sglif.backend.ordensservico.domain.PecaEstoqueQueryPort;
import ifce.sglif.backend.ordensservico.domain.PecaEstoqueView;
import ifce.sglif.backend.shared.domain.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PecaEstoqueJdbcQueryAdapter implements PecaEstoqueQueryPort {

    private static final String BASE_SELECT = """
            SELECT pe.id_peca,
                   pe.codigo_sku,
                   pe.nome_descricao,
                   pe.categoria,
                   pe.quantidade_disponivel,
                   pe.estoque_minimo,
                   pe.ativo,
                   pe.data_cadastro,
                   pe.atualizado_em,
                   pe.excluido_em
            FROM peca_estoque pe
            """;

    private final JdbcClient jdbcClient;

    public PecaEstoqueJdbcQueryAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public PageResult<PecaEstoqueView> listarPaginado(
            String busca,
            String categoria,
            boolean incluirInativas,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (!incluirInativas) {
            where.append(" AND pe.ativo = TRUE ");
        }
        if (categoria != null && !categoria.isBlank()) {
            where.append(" AND LOWER(pe.categoria) = :categoria ");
            params.put("categoria", categoria.trim().toLowerCase(Locale.ROOT));
        }
        if (busca != null && !busca.isBlank()) {
            where.append("""
                     AND (LOWER(pe.codigo_sku) LIKE :busca
                          OR LOWER(pe.nome_descricao) LIKE :busca
                          OR LOWER(pe.categoria) LIKE :busca)
                    """);
            params.put("busca", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }

        long totalElements = jdbcClient.sql("SELECT COUNT(*) FROM peca_estoque pe " + where)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String listSql = BASE_SELECT + where + """
                ORDER BY pe.ativo DESC, pe.codigo_sku ASC, pe.id_peca ASC
                LIMIT :limit OFFSET :offset
                """;

        List<PecaEstoqueView> content = jdbcClient.sql(listSql)
                .params(pageParams)
                .query((rs, rowNum) -> mapView(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    @Override
    public Optional<PecaEstoqueView> buscarPorId(Long idPeca) {
        if (idPeca == null) {
            return Optional.empty();
        }
        return jdbcClient.sql(BASE_SELECT + " WHERE pe.id_peca = :idPeca ")
                .param("idPeca", idPeca)
                .query((rs, rowNum) -> mapView(rs))
                .optional();
    }

    private PecaEstoqueView mapView(ResultSet rs) throws SQLException {
        int disponivel = rs.getInt("quantidade_disponivel");
        int minimo = rs.getInt("estoque_minimo");
        return new PecaEstoqueView(
                rs.getLong("id_peca"),
                rs.getString("codigo_sku"),
                rs.getString("nome_descricao"),
                rs.getString("categoria"),
                disponivel,
                minimo,
                disponivel <= minimo,
                rs.getBoolean("ativo"),
                toInstant(rs, "data_cadastro"),
                toInstant(rs, "atualizado_em"),
                toInstant(rs, "excluido_em"));
    }

    private Instant toInstant(ResultSet rs, String col) throws SQLException {
        OffsetDateTime value = rs.getObject(col, OffsetDateTime.class);
        return value != null ? value.toInstant() : null;
    }
}
