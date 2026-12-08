package ifce.sglif.backend.auth.application;

import ifce.sglif.backend.auditoria.application.RegistrarAuditoriaUseCase;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.auth.domain.RefreshTokenRepository;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.UnauthorizedDomainException;
import ifce.sglif.backend.shared.infrastructure.ClientIpResolver;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlterarSenhaUseCase {

    private final CurrentActorProvider currentActorProvider;
    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final RegistrarAuditoriaUseCase registrarAuditoriaUseCase;
    private final ClientIpResolver clientIpResolver;
    private final Clock clock;

    public AlterarSenhaUseCase(
            CurrentActorProvider currentActorProvider,
            UsuarioRepository usuarioRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            RegistrarAuditoriaUseCase registrarAuditoriaUseCase,
            ClientIpResolver clientIpResolver,
            Clock clock) {
        this.currentActorProvider = currentActorProvider;
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.registrarAuditoriaUseCase = registrarAuditoriaUseCase;
        this.clientIpResolver = clientIpResolver;
        this.clock = clock;
    }

    @Transactional
    public void executar(String senhaAtual, String novaSenha) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        Usuario usuario = usuarioRepository.buscarPorId(actor.idUsuario())
                .orElseThrow(() -> new UnauthorizedDomainException("SESSION_REVOKED", "Sessão inválida."));

        if (!usuario.estaAtivo()) {
            throw new UnauthorizedDomainException("SESSION_REVOKED", "Conta de usuário encontra-se inativa.");
        }
        if (senhaAtual == null || !passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new BusinessRuleException("INVALID_CURRENT_PASSWORD", "Senha atual incorreta.");
        }
        if (novaSenha == null || novaSenha.length() < 8) {
            throw new BusinessRuleException("INVALID_NEW_PASSWORD", "Nova senha deve possuir no mínimo 8 caracteres.");
        }

        Instant agora = Instant.now(clock);
        usuario.alterarSenhaHash(passwordEncoder.encode(novaSenha), agora);
        usuarioRepository.salvar(usuario);
        refreshTokenRepository.revogarTodosAtivosDoUsuario(usuario.getId(), agora);

        registrarAuditoriaUseCase.registrar(
                usuario.getId(),
                AcaoAuditoria.UPDATE,
                "USUARIO",
                usuario.getId(),
                Map.of("operacao", "ALTERAR_SENHA"),
                clientIpResolver.resolveCurrentIp());
    }
}
