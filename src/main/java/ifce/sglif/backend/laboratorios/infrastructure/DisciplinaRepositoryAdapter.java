package ifce.sglif.backend.laboratorios.infrastructure;

import ifce.sglif.backend.laboratorios.domain.Disciplina;
import ifce.sglif.backend.laboratorios.domain.DisciplinaRepository;
import ifce.sglif.backend.laboratorios.domain.DisciplinaView;
import ifce.sglif.backend.shared.domain.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DisciplinaRepositoryAdapter implements DisciplinaRepository {

    private static final String SELECT_VIEW = """
            SELECT d.id_disciplina,
                   d.codigo,
                   d.nome,
                   d.periodo_letivo,
                   d.id_docente,
                   u.nome_completo AS nome_docente,
                   u.matricula_siape AS matricula_docente,
                   d.id_laboratorio,
                   l.nome_identificacao AS nome_laboratorio,
                   l.bloco,
                   l.sala,
                   d.ativo,
                   d.data_cadastro
            FROM disciplina d
            JOIN usuario u ON u.id_usuario = d.id_docente
            JOIN laboratorio l ON l.id_laboratorio = d.id_laboratorio
            """;

    private final DisciplinaJpaRepository jpaRepository;
    private final DisciplinaJpaMapper mapper;
    private final JdbcClient jdbcClient;

    public DisciplinaRepositoryAdapter(
            DisciplinaJpaRepository jpaRepository,
            DisciplinaJpaMapper mapper,
            JdbcClient jdbcClient) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Disciplina salvar(Disciplina disciplina) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(disciplina)));
    }

    @Override
    public Optional<Disciplina> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<DisciplinaView> buscarViewPorId(Long id) {
        return jdbcClient.sql(SELECT_VIEW + " WHERE d.id_disciplina = :id ")
                .param("id", id)
                .query((rs, rowNum) -> mapView(rs))
                .optional();
    }

    @Override
    public boolean existeOferta(String codigo, String periodoLetivo, Long idDocente, Long idLaboratorio) {
        return jpaRepository.existsByCodigoAndPeriodoLetivoAndIdDocenteAndIdLaboratorio(
                codigo, periodoLetivo, idDocente, idLaboratorio);
    }

    @Override
    public PageResult<DisciplinaView> listarPaginado(
            Long idLaboratorio,
            Long idDocente,
            Boolean ativo,
            String busca,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (idLaboratorio != null) {
            where.append(" AND d.id_laboratorio = :idLaboratorio ");
            params.put("idLaboratorio", idLaboratorio);
        }
        if (idDocente != null) {
            where.append(" AND d.id_docente = :idDocente ");
            params.put("idDocente", idDocente);
        }
        if (ativo != null) {
            where.append(" AND d.ativo = :ativo ");
            params.put("ativo", ativo);
        }
        if (busca != null && !busca.isBlank()) {
            where.append("""
                     AND (LOWER(d.codigo) LIKE :busca
                       OR LOWER(d.nome) LIKE :busca
                       OR LOWER(d.periodo_letivo) LIKE :busca
                       OR LOWER(u.nome_completo) LIKE :busca
                       OR LOWER(l.nome_identificacao) LIKE :busca)
                    """);
            params.put("busca", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }

        String countSql = """
                SELECT COUNT(*)
                FROM disciplina d
                JOIN usuario u ON u.id_usuario = d.id_docente
                JOIN laboratorio l ON l.id_laboratorio = d.id_laboratorio
                """ + where;

        long totalElements = jdbcClient.sql(countSql)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String dataSql = SELECT_VIEW + where + """
                ORDER BY d.ativo DESC, d.periodo_letivo DESC, d.codigo ASC, d.id_disciplina ASC
                LIMIT :limit OFFSET :offset
                """;

        List<DisciplinaView> content = jdbcClient.sql(dataSql)
                .params(pageParams)
                .query((rs, rowNum) -> mapView(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    private DisciplinaView mapView(ResultSet rs) throws SQLException {
        OffsetDateTime dataCadastro = rs.getObject("data_cadastro", OffsetDateTime.class);
        return new DisciplinaView(
                rs.getLong("id_disciplina"),
                rs.getString("codigo"),
                rs.getString("nome"),
                rs.getString("periodo_letivo"),
                rs.getLong("id_docente"),
                rs.getString("nome_docente"),
                rs.getString("matricula_docente"),
                rs.getLong("id_laboratorio"),
                rs.getString("nome_laboratorio"),
                rs.getString("bloco"),
                rs.getString("sala"),
                rs.getBoolean("ativo"),
                dataCadastro != null ? dataCadastro.toInstant() : null);
    }
}
