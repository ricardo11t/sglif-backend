package ifce.sglif.backend.auditoria.infrastructure;

import ifce.sglif.backend.auditoria.domain.FiltroAuditoria;
import ifce.sglif.backend.auditoria.domain.LogAuditoria;
import ifce.sglif.backend.auditoria.domain.LogAuditoriaRepository;
import ifce.sglif.backend.auditoria.domain.LogAuditoriaView;
import ifce.sglif.backend.shared.domain.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

@Repository
public class LogAuditoriaRepositoryAdapter implements LogAuditoriaRepository {

    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final LogAuditoriaJpaRepository jpaRepository;
    private final JdbcClient jdbcClient;
    private final ObjectMapper objectMapper;

    public LogAuditoriaRepositoryAdapter(
            LogAuditoriaJpaRepository jpaRepository,
            JdbcClient jdbcClient,
            ObjectMapper objectMapper) {
        this.jpaRepository = jpaRepository;
        this.jdbcClient = jdbcClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public void salvar(LogAuditoria log) {
        LogAuditoriaJpaEntity entity = new LogAuditoriaJpaEntity();
        entity.setIdUsuario(log.idUsuario());
        entity.setAcaoRealizada(log.acaoRealizada());
        entity.setEntidadeAfetada(log.entidadeAfetada());
        entity.setIdRegistroAfetado(log.idRegistroAfetado());
        entity.setDetalhesJson(log.detalhes() == null ? null : objectMapper.writeValueAsString(log.detalhes()));
        entity.setTimestampExato(log.timestampExato());
        entity.setIpOrigem(log.ipOrigem());
        jpaRepository.save(entity);
    }

    @Override
    public PageResult<LogAuditoriaView> buscarPaginado(FiltroAuditoria filtro, int page, int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (filtro != null) {
            if (filtro.entidade() != null && !filtro.entidade().isBlank()) {
                where.append(" AND UPPER(l.entidade_afetada) = UPPER(:entidade) ");
                params.put("entidade", filtro.entidade().trim());
            }
            if (filtro.acao() != null) {
                where.append(" AND l.acao_realizada = :acao ");
                params.put("acao", filtro.acao().name());
            }
            if (filtro.idUsuario() != null) {
                where.append(" AND l.id_usuario = :idUsuario ");
                params.put("idUsuario", filtro.idUsuario());
            }
            if (filtro.inicio() != null) {
                where.append(" AND l.timestamp_exato >= :inicio ");
                params.put("inicio", OffsetDateTime.ofInstant(filtro.inicio(), ZoneOffset.UTC));
            }
            if (filtro.fim() != null) {
                where.append(" AND l.timestamp_exato <= :fim ");
                params.put("fim", OffsetDateTime.ofInstant(filtro.fim(), ZoneOffset.UTC));
            }
        }

        String countSql = "SELECT COUNT(*) FROM log_auditoria l " + where;
        long totalElements = jdbcClient.sql(countSql).params(params).query(Long.class).single();

        int offset = page * size;
        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", offset);

        String dataSql = """
                SELECT l.id_log,
                       l.id_usuario,
                       u.nome_completo AS nome_usuario,
                       u.email_institucional AS email_usuario,
                       l.acao_realizada,
                       l.entidade_afetada,
                       l.id_registro_afetado,
                       l.detalhes_json::text AS detalhes_json,
                       l.timestamp_exato,
                       l.ip_origem
                FROM log_auditoria l
                JOIN usuario u ON u.id_usuario = l.id_usuario
                """ + where + """
                ORDER BY l.timestamp_exato DESC, l.id_log DESC
                LIMIT :limit OFFSET :offset
                """;

        List<LogAuditoriaView> content = jdbcClient.sql(dataSql)
                .params(pageParams)
                .query((rs, rowNum) -> mapRow(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    private LogAuditoriaView mapRow(ResultSet rs) throws SQLException {
        String rawJson = rs.getString("detalhes_json");
        Map<String, Object> detalhes = (rawJson == null || rawJson.isBlank())
                ? null
                : objectMapper.readValue(rawJson, MAP_TYPE);
        OffsetDateTime odt = rs.getObject("timestamp_exato", OffsetDateTime.class);
        Instant timestamp = odt != null ? odt.toInstant() : null;
        return new LogAuditoriaView(
                rs.getLong("id_log"),
                rs.getLong("id_usuario"),
                rs.getString("nome_usuario"),
                rs.getString("email_usuario"),
                rs.getString("acao_realizada"),
                rs.getString("entidade_afetada"),
                rs.getLong("id_registro_afetado"),
                detalhes,
                timestamp,
                rs.getString("ip_origem"));
    }
}
