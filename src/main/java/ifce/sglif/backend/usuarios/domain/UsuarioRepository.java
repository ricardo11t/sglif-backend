package ifce.sglif.backend.usuarios.domain;

import ifce.sglif.backend.shared.domain.PageResult;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;

public interface UsuarioRepository {

    Usuario salvar(Usuario usuario);

    List<Usuario> salvarTodos(List<Usuario> usuarios);

    Optional<Usuario> buscarPorId(Long id);

    Optional<Usuario> buscarPorEmailOuMatricula(String login);

    boolean existePorEmail(String emailNormalizado);

    boolean existePorEmailOutroId(String emailNormalizado, Long idIgnorado);

    boolean existePorMatricula(String matricula);

    boolean existePorMatriculaOutroId(String matricula, Long idIgnorado);

    Set<String> buscarEmailsExistentes(Collection<String> emailsNormalizados);

    Set<String> buscarMatriculasExistentes(Collection<String> matriculas);

    PageResult<UsuarioResumo> listarPaginado(
            String busca,
            PerfilAcesso perfil,
            StatusConta status,
            int page,
            int size);

    List<UsuarioResumo> listarDocentesAtivos(String busca);

    List<UsuarioResumo> listarTecnicosAtivos(String busca);

    boolean existeAdministradorAtivo();
}
