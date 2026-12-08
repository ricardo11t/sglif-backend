package ifce.sglif.backend.usuarios.infrastructure;

import ifce.sglif.backend.shared.domain.PageResult;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.StatusConta;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class UsuarioRepositoryAdapter implements UsuarioRepository {

    private final UsuarioJpaRepository jpaRepository;
    private final UsuarioJpaMapper mapper;
    private final JdbcClient jdbcClient;

    public UsuarioRepositoryAdapter(
            UsuarioJpaRepository jpaRepository,
            UsuarioJpaMapper mapper,
            JdbcClient jdbcClient) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Usuario salvar(Usuario usuario) {
        return mapper.toDomain(jpaRepository.save(mapper.toEntity(usuario)));
    }

    @Override
    public List<Usuario> salvarTodos(List<Usuario> usuarios) {
        List<UsuarioJpaEntity> entities = usuarios.stream().map(mapper::toEntity).toList();
        return jpaRepository.saveAll(entities).stream().map(mapper::toDomain).toList();
    }

    @Override
    public Optional<Usuario> buscarPorId(Long id) {
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public Optional<Usuario> buscarPorEmailOuMatricula(String login) {
        return jpaRepository.findByEmailOrMatricula(login).map(mapper::toDomain);
    }

    @Override
    public boolean existePorEmail(String emailNormalizado) {
        return jpaRepository.existsByEmailNormalized(emailNormalizado);
    }

    @Override
    public boolean existePorEmailOutroId(String emailNormalizado, Long idIgnorado) {
        return jpaRepository.existsByEmailNormalizedAndIdNot(emailNormalizado, idIgnorado);
    }

    @Override
    public boolean existePorMatricula(String matricula) {
        return jpaRepository.existsByMatriculaSiape(matricula);
    }

    @Override
    public boolean existePorMatriculaOutroId(String matricula, Long idIgnorado) {
        return jpaRepository.existsByMatriculaSiapeAndIdNot(matricula, idIgnorado);
    }

    @Override
    public Set<String> buscarEmailsExistentes(Collection<String> emailsNormalizados) {
        if (emailsNormalizados == null || emailsNormalizados.isEmpty()) {
            return Set.of();
        }
        return jpaRepository.findExistingEmailsNormalized(emailsNormalizados);
    }

    @Override
    public Set<String> buscarMatriculasExistentes(Collection<String> matriculas) {
        if (matriculas == null || matriculas.isEmpty()) {
            return Set.of();
        }
        return jpaRepository.findExistingMatriculas(matriculas);
    }

    @Override
    public PageResult<UsuarioResumo> listarPaginado(
            String busca,
            PerfilAcesso perfil,
            StatusConta status,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (busca != null && !busca.isBlank()) {
            where.append("""
                     AND (LOWER(u.nome_completo) LIKE :busca
                       OR LOWER(u.email_institucional) LIKE :busca
                       OR LOWER(u.matricula_siape) LIKE :busca)
                    """);
            params.put("busca", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }
        if (perfil != null) {
            where.append(" AND u.perfil_acesso = :perfil ");
            params.put("perfil", perfil.name());
        }
        if (status != null) {
            where.append(" AND u.status_conta = :status ");
            params.put("status", status.name());
        }

        long totalElements = jdbcClient.sql("SELECT COUNT(*) FROM usuario u " + where)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String sql = """
                SELECT u.id_usuario,
                       u.nome_completo,
                       u.matricula_siape,
                       u.email_institucional,
                       u.perfil_acesso,
                       u.status_conta,
                       u.data_cadastro,
                       u.atualizado_em
                FROM usuario u
                """ + where + """
                ORDER BY u.nome_completo ASC, u.id_usuario ASC
                LIMIT :limit OFFSET :offset
                """;

        List<UsuarioResumo> content = jdbcClient.sql(sql)
                .params(pageParams)
                .query((rs, rowNum) -> mapResumo(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    @Override
    public List<UsuarioResumo> listarDocentesAtivos(String busca) {
        return listarAtivosPorPerfis("u.perfil_acesso = 'DOCENTE'", busca);
    }

    @Override
    public List<UsuarioResumo> listarTecnicosAtivos(String busca) {
        return listarAtivosPorPerfis("u.perfil_acesso IN ('TECNICO', 'ADMINISTRADOR')", busca);
    }

    private List<UsuarioResumo> listarAtivosPorPerfis(String perfilClause, String busca) {
        StringBuilder sql = new StringBuilder("""
                SELECT u.id_usuario,
                       u.nome_completo,
                       u.matricula_siape,
                       u.email_institucional,
                       u.perfil_acesso,
                       u.status_conta,
                       u.data_cadastro,
                       u.atualizado_em
                FROM usuario u
                WHERE\s""").append(perfilClause).append(" AND u.status_conta = 'ATIVO' ");
        Map<String, Object> params = new LinkedHashMap<>();
        if (busca != null && !busca.isBlank()) {
            sql.append("""
                     AND (LOWER(u.nome_completo) LIKE :busca
                       OR LOWER(u.matricula_siape) LIKE :busca
                       OR LOWER(u.email_institucional) LIKE :busca)
                    """);
            params.put("busca", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }
        sql.append(" ORDER BY u.nome_completo ASC LIMIT 50 ");

        return jdbcClient.sql(sql.toString())
                .params(params)
                .query((rs, rowNum) -> mapResumo(rs))
                .list();
    }

    @Override
    public boolean existeAdministradorAtivo() {
        return jpaRepository.existsByPerfilAcessoAndStatusConta(PerfilAcesso.ADMINISTRADOR, StatusConta.ATIVO);
    }

    private UsuarioResumo mapResumo(ResultSet rs) throws SQLException {
        OffsetDateTime dataCadastro = rs.getObject("data_cadastro", OffsetDateTime.class);
        OffsetDateTime atualizadoEm = rs.getObject("atualizado_em", OffsetDateTime.class);
        return new UsuarioResumo(
                rs.getLong("id_usuario"),
                rs.getString("nome_completo"),
                rs.getString("matricula_siape"),
                rs.getString("email_institucional"),
                PerfilAcesso.valueOf(rs.getString("perfil_acesso")),
                StatusConta.valueOf(rs.getString("status_conta")),
                dataCadastro != null ? dataCadastro.toInstant() : null,
                atualizadoEm != null ? atualizadoEm.toInstant() : null);
    }
}
