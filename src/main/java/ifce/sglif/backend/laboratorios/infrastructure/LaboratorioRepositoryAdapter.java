package ifce.sglif.backend.laboratorios.infrastructure;

import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.LaboratorioResumo;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.shared.domain.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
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
public class LaboratorioRepositoryAdapter implements LaboratorioRepository {

    private final LaboratorioJpaRepository jpaRepository;
    private final DocenteLaboratorioJpaRepository vinculoJpaRepository;
    private final LaboratorioJpaMapper mapper;
    private final JdbcClient jdbcClient;

    public LaboratorioRepositoryAdapter(
            LaboratorioJpaRepository jpaRepository,
            DocenteLaboratorioJpaRepository vinculoJpaRepository,
            LaboratorioJpaMapper mapper,
            JdbcClient jdbcClient) {
        this.jpaRepository = jpaRepository;
        this.vinculoJpaRepository = vinculoJpaRepository;
        this.mapper = mapper;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Laboratorio salvar(Laboratorio laboratorio) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(laboratorio)));
    }

    @Override
    public Optional<Laboratorio> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Laboratorio> buscarAtivoPorBlocoESala(String bloco, String sala) {
        return jpaRepository.findAtivoByBlocoAndSala(bloco, sala).map(mapper::toDomain);
    }

    @Override
    public Optional<Laboratorio> buscarAtivoPorBlocoESalaOutroId(String bloco, String sala, Long idIgnorado) {
        return jpaRepository.findAtivoByBlocoAndSalaAndIdNot(bloco, sala, idIgnorado).map(mapper::toDomain);
    }

    @Override
    public PageResult<LaboratorioResumo> listarPaginado(
            String bloco,
            String curso,
            StatusLaboratorio status,
            String busca,
            Long idDocenteParaFlag,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (bloco != null && !bloco.isBlank()) {
            where.append(" AND LOWER(TRIM(l.bloco)) = LOWER(TRIM(:bloco)) ");
            params.put("bloco", bloco);
        }
        if (curso != null && !curso.isBlank()) {
            where.append(" AND LOWER(TRIM(l.curso)) = LOWER(TRIM(:curso)) ");
            params.put("curso", curso);
        }
        if (status != null) {
            where.append(" AND l.status_laboratorio = :status ");
            params.put("status", status.name());
        }
        if (busca != null && !busca.isBlank()) {
            where.append("""
                     AND (LOWER(l.nome_identificacao) LIKE :busca
                       OR LOWER(l.bloco) LIKE :busca
                       OR LOWER(l.sala) LIKE :busca
                       OR LOWER(COALESCE(l.curso, '')) LIKE :busca)
                    """);
            params.put("busca", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }

        long totalElements = jdbcClient.sql("SELECT COUNT(*) FROM laboratorio l " + where)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String vinculadoExpr;
        if (idDocenteParaFlag != null) {
            vinculadoExpr = """
                    EXISTS (
                        SELECT 1 FROM docente_laboratorio dl
                        WHERE dl.id_laboratorio = l.id_laboratorio
                          AND dl.id_docente = :idDocente
                          AND dl.ativo = TRUE
                          AND (dl.data_inicio_acesso IS NULL OR dl.data_inicio_acesso <= CURRENT_DATE)
                          AND (dl.data_fim_acesso IS NULL OR dl.data_fim_acesso >= CURRENT_DATE)
                    ) AS vinculado_ao_docente
                    """;
            pageParams.put("idDocente", idDocenteParaFlag);
        } else {
            vinculadoExpr = " FALSE AS vinculado_ao_docente ";
        }

        String sql = """
                SELECT l.id_laboratorio,
                       l.nome_identificacao,
                       l.bloco,
                       l.sala,
                       l.curso,
                       l.capacidade_alunos,
                       l.status_laboratorio,
                       l.previsao_retorno,
                       l.data_cadastro,
                       l.atualizado_em,
                """ + vinculadoExpr + """
                 FROM laboratorio l
                """ + where + """
                ORDER BY l.bloco ASC, l.sala ASC, l.id_laboratorio ASC
                LIMIT :limit OFFSET :offset
                """;

        List<LaboratorioResumo> content = jdbcClient.sql(sql)
                .params(pageParams)
                .query((rs, rowNum) -> mapResumo(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    @Override
    public boolean docentePossuiVinculoAtivo(Long idLaboratorio, Long idDocente) {
        if (idLaboratorio == null || idDocente == null) {
            return false;
        }
        Integer exists = jdbcClient.sql("""
                SELECT CASE WHEN EXISTS (
                    SELECT 1 FROM docente_laboratorio dl
                    WHERE dl.id_laboratorio = :idLaboratorio
                      AND dl.id_docente = :idDocente
                      AND dl.ativo = TRUE
                      AND (dl.data_inicio_acesso IS NULL OR dl.data_inicio_acesso <= CURRENT_DATE)
                      AND (dl.data_fim_acesso IS NULL OR dl.data_fim_acesso >= CURRENT_DATE)
                ) THEN 1 ELSE 0 END
                """)
                .param("idLaboratorio", idLaboratorio)
                .param("idDocente", idDocente)
                .query(Integer.class)
                .single();
        return exists != null && exists == 1;
    }

    private LaboratorioResumo mapResumo(ResultSet rs) throws SQLException {
        OffsetDateTime dataCadastro = rs.getObject("data_cadastro", OffsetDateTime.class);
        OffsetDateTime atualizadoEm = rs.getObject("atualizado_em", OffsetDateTime.class);
        return new LaboratorioResumo(
                rs.getLong("id_laboratorio"),
                rs.getString("nome_identificacao"),
                rs.getString("bloco"),
                rs.getString("sala"),
                rs.getString("curso"),
                rs.getObject("capacidade_alunos", Integer.class),
                StatusLaboratorio.valueOf(rs.getString("status_laboratorio")),
                rs.getObject("previsao_retorno", LocalDate.class),
                dataCadastro != null ? dataCadastro.toInstant() : null,
                atualizadoEm != null ? atualizadoEm.toInstant() : null,
                rs.getBoolean("vinculado_ao_docente"));
    }
}
