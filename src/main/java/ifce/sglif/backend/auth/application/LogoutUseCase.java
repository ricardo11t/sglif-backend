package ifce.sglif.backend.auth.application;

import ifce.sglif.backend.auditoria.application.RegistrarAuditoriaUseCase;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.auth.domain.RefreshTokenRepository;
import ifce.sglif.backend.auth.infrastructure.JwtTokenProvider;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.infrastructure.ClientIpResolver;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LogoutUseCase {

    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final CurrentActorProvider currentActorProvider;
    private final RegistrarAuditoriaUseCase registrarAuditoriaUseCase;
    private final ClientIpResolver clientIpResolver;
    private final Clock clock;

    public LogoutUseCase(
            RefreshTokenRepository refreshTokenRepository,
            JwtTokenProvider jwtTokenProvider,
            CurrentActorProvider currentActorProvider,
            RegistrarAuditoriaUseCase registrarAuditoriaUseCase,
            ClientIpResolver clientIpResolver,
            Clock clock) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.currentActorProvider = currentActorProvider;
        this.registrarAuditoriaUseCase = registrarAuditoriaUseCase;
        this.clientIpResolver = clientIpResolver;
        this.clock = clock;
    }

    @Transactional
    public void executar(String rawRefreshToken) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        Instant agora = Instant.now(clock);

        if (rawRefreshToken != null && !rawRefreshToken.isBlank()) {
            String tokenHash = jwtTokenProvider.hashToken(rawRefreshToken.trim());
            refreshTokenRepository.buscarPorHash(tokenHash)
                    .filter(token -> token.getIdUsuario().equals(actor.idUsuario()))
                    .ifPresent(token -> {
                        token.revogar(agora);
                        refreshTokenRepository.salvar(token);
                    });
        }

        registrarAuditoriaUseCase.registrar(
                actor.idUsuario(),
                AcaoAuditoria.LOGOUT,
                "USUARIO",
                actor.idUsuario(),
                null,
                clientIpResolver.resolveCurrentIp());
    }
}
