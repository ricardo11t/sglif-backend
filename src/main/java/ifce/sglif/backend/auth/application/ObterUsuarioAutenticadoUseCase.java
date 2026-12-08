package ifce.sglif.backend.auth.application;

import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.UnauthorizedDomainException;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ObterUsuarioAutenticadoUseCase {

    private final CurrentActorProvider currentActorProvider;
    private final UsuarioRepository usuarioRepository;

    public ObterUsuarioAutenticadoUseCase(
            CurrentActorProvider currentActorProvider,
            UsuarioRepository usuarioRepository) {
        this.currentActorProvider = currentActorProvider;
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public UsuarioResumo executar() {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        Usuario usuario = usuarioRepository.buscarPorId(actor.idUsuario())
                .orElseThrow(() -> new UnauthorizedDomainException("SESSION_REVOKED", "Usuário autenticado não encontrado."));
        if (!usuario.estaAtivo()) {
            throw new UnauthorizedDomainException("SESSION_REVOKED", "Conta de usuário encontra-se inativa.");
        }
        return UsuarioResumo.from(usuario);
    }
}
