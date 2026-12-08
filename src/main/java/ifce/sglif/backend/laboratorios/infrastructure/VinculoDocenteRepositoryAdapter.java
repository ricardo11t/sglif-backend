package ifce.sglif.backend.laboratorios.infrastructure;

import ifce.sglif.backend.laboratorios.domain.TipoVinculo;
import ifce.sglif.backend.laboratorios.domain.VinculoDocente;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteRepository;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteView;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class VinculoDocenteRepositoryAdapter implements VinculoDocenteRepository {

    private static final String SELECT_VIEW = """
            SELECT dl.id_vinculo,
                   dl.id_docente,
                   u.nome_completo AS nome_docente,
                   u.matricula_siape AS matricula_docente,
                   u.email_institucional AS email_docente,
                   dl.id_laboratorio,
                   dl.id_disciplina,
                   d.codigo AS codigo_disciplina,
                   d.nome AS nome_disciplina,
                   dl.tipo_vinculo,
                   dl.ativo,
                   dl.data_inicio_acesso,
                   dl.data_fim_acesso,
                   dl.data_vinculo,
                   dl.excluido_em
            FROM docente_laboratorio dl
            JOIN usuario u ON u.id_usuario = dl.id_docente
            LEFT JOIN disciplina d ON d.id_disciplina = dl.id_disciplina
            """;

    private final DocenteLaboratorioJpaRepository jpaRepository;
    private final DocenteLaboratorioJpaMapper mapper;
    private final JdbcClient jdbcClient;

    public VinculoDocenteRepositoryAdapter(
            DocenteLaboratorioJpaRepository jpaRepository,
            DocenteLaboratorioJpaMapper mapper,
            JdbcClient jdbcClient) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public VinculoDocente salvar(VinculoDocente vinculo) {
        return mapper.toDomain(jpaRepository.saveAndFlush(mapper.toEntity(vinculo)));
    }

    @Override
    public Optional<VinculoDocente> buscarPorId(Long idVinculo) {
        return jpaRepository.findById(idVinculo).map(mapper::toDomain);
    }

    @Override
    public Optional<VinculoDocenteView> buscarViewPorId(Long idVinculo) {
        return jdbcClient.sql(SELECT_VIEW + " WHERE dl.id_vinculo = :idVinculo ")
                .param("idVinculo", idVinculo)
                .query((rs, rowNum) -> mapView(rs))
                .optional();
    }

    @Override
    public boolean existeVinculoAtivoSemDisciplina(Long idDocente, Long idLaboratorio, TipoVinculo tipoVinculo) {
        return jpaRepository.existsByIdDocenteAndIdLaboratorioAndTipoVinculoAndIdDisciplinaIsNullAndAtivoTrue(
                idDocente, idLaboratorio, tipoVinculo);
    }

    @Override
    public boolean existeVinculoVigenteOuFuturo(Long idDocente, Long idLaboratorio, LocalDate hoje) {
        if (idDocente == null || idLaboratorio == null) {
            return false;
        }
        Integer exists = jdbcClient.sql("""
                SELECT CASE WHEN EXISTS (
                    SELECT 1 FROM docente_laboratorio dl
                    WHERE dl.id_docente = :idDocente
                      AND dl.id_laboratorio = :idLaboratorio
                      AND dl.ativo = TRUE
                      AND (dl.data_fim_acesso IS NULL OR dl.data_fim_acesso >= :hoje)
                ) THEN 1 ELSE 0 END
                """)
                .param("idDocente", idDocente)
                .param("idLaboratorio", idLaboratorio)
                .param("hoje", hoje)
                .query(Integer.class)
                .single();
        return exists != null && exists == 1;
    }

    @Override
    public Optional<VinculoDocente> buscarSolicitacaoTemporariaAtiva(Long idDocente, Long idLaboratorio) {
        if (idDocente == null || idLaboratorio == null) {
            return Optional.empty();
        }
        return jpaRepository
                .findFirstByIdDocenteAndIdLaboratorioAndTipoVinculoAndIdDisciplinaIsNullAndAtivoTrue(
                        idDocente, idLaboratorio, TipoVinculo.SOLICITACAO_TEMPORARIA)
                .map(mapper::toDomain);
    }

    @Override
    public List<VinculoDocente> buscarAtivosPorDisciplina(Long idDisciplina) {
        return jpaRepository.findByIdDisciplinaAndAtivoTrue(idDisciplina).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<VinculoDocenteView> listarPorLaboratorio(Long idLaboratorio, boolean somenteAtivos) {
        String sql = SELECT_VIEW
                + " WHERE dl.id_laboratorio = :idLaboratorio "
                + (somenteAtivos ? " AND dl.ativo = TRUE " : "")
                + " ORDER BY dl.ativo DESC, dl.data_vinculo DESC, dl.id_vinculo DESC ";

        return jdbcClient.sql(sql)
                .param("idLaboratorio", idLaboratorio)
                .query((rs, rowNum) -> mapView(rs))
                .list();
    }

    private VinculoDocenteView mapView(ResultSet rs) throws SQLException {
        OffsetDateTime dataVinculo = rs.getObject("data_vinculo", OffsetDateTime.class);
        OffsetDateTime excluidoEm = rs.getObject("excluido_em", OffsetDateTime.class);
        return new VinculoDocenteView(
                rs.getLong("id_vinculo"),
                rs.getLong("id_docente"),
                rs.getString("nome_docente"),
                rs.getString("matricula_docente"),
                rs.getString("email_docente"),
                rs.getLong("id_laboratorio"),
                rs.getObject("id_disciplina", Long.class),
                rs.getString("codigo_disciplina"),
                rs.getString("nome_disciplina"),
                TipoVinculo.valueOf(rs.getString("tipo_vinculo")),
                rs.getBoolean("ativo"),
                rs.getObject("data_inicio_acesso", LocalDate.class),
                rs.getObject("data_fim_acesso", LocalDate.class),
                dataVinculo != null ? dataVinculo.toInstant() : null,
                excluidoEm != null ? excluidoEm.toInstant() : null);
    }
}
