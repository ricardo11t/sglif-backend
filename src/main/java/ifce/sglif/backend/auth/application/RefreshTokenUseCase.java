package ifce.sglif.backend.auth.application;

import ifce.sglif.backend.auth.domain.RefreshToken;
import ifce.sglif.backend.auth.domain.RefreshTokenRepository;
import ifce.sglif.backend.auth.infrastructure.JwtTokenProvider;
import ifce.sglif.backend.shared.domain.UnauthorizedDomainException;
import ifce.sglif.backend.shared.infrastructure.ClientIpResolver;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;
import java.time.Clock;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RefreshTokenUseCase {

    private final RefreshTokenRepository refreshTokenRepository;
    private final UsuarioRepository usuarioRepository;
    private final JwtTokenProvider jwtTokenProvider;
    private final ClientIpResolver clientIpResolver;
    private final Clock clock;

    public RefreshTokenUseCase(
            RefreshTokenRepository refreshTokenRepository,
            UsuarioRepository usuarioRepository,
            JwtTokenProvider jwtTokenProvider,
            ClientIpResolver clientIpResolver,
            Clock clock) {
        this.refreshTokenRepository = refreshTokenRepository;
        this.usuarioRepository = usuarioRepository;
        this.jwtTokenProvider = jwtTokenProvider;
        this.clientIpResolver = clientIpResolver;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = UnauthorizedDomainException.class)
    public AuthResult executar(String rawRefreshToken) {
        if (rawRefreshToken == null || rawRefreshToken.isBlank()) {
            throw new UnauthorizedDomainException("INVALID_REFRESH_TOKEN", "Refresh token ausente ou inválido.");
        }

        String tokenHash = jwtTokenProvider.hashToken(rawRefreshToken.trim());
        RefreshToken tokenAtual = refreshTokenRepository.buscarPorHash(tokenHash)
                .orElseThrow(() -> new UnauthorizedDomainException("INVALID_REFRESH_TOKEN", "Refresh token inválido."));

        Instant agora = Instant.now(clock);
        if (!tokenAtual.estaValido(agora)) {
            throw new UnauthorizedDomainException(
                    "REFRESH_TOKEN_EXPIRED_OR_REVOKED",
                    "Refresh token expirado ou já revogado.");
        }

        Usuario usuario = usuarioRepository.buscarPorId(tokenAtual.getIdUsuario())
                .orElseThrow(() -> new UnauthorizedDomainException("SESSION_REVOKED", "Usuário da sessão não encontrado."));

        if (!usuario.estaAtivo()) {
            tokenAtual.revogar(agora);
            refreshTokenRepository.salvar(tokenAtual);
            throw new UnauthorizedDomainException(
                    "SESSION_REVOKED",
                    "Conta inativa. Sessão encerrada.");
        }

        tokenAtual.revogar(agora);
        refreshTokenRepository.salvar(tokenAtual);

        String novoRawRefresh = jwtTokenProvider.gerarRefreshTokenOpaco();
        String novoHash = jwtTokenProvider.hashToken(novoRawRefresh);
        String ipOrigem = clientIpResolver.resolveCurrentIp();

        RefreshToken novoToken = RefreshToken.criar(
                usuario.getId(),
                novoHash,
                agora,
                jwtTokenProvider.calcularExpiracaoRefresh(agora),
                ipOrigem);
        refreshTokenRepository.salvar(novoToken);

        String accessToken = jwtTokenProvider.gerarAccessToken(usuario, agora);
        return new AuthResult(
                accessToken,
                "Bearer",
                jwtTokenProvider.getAccessTokenExpiresInSeconds(),
                novoRawRefresh,
                jwtTokenProvider.getRefreshTokenExpiresInSeconds(),
                UsuarioResumo.from(usuario));
    }
}
