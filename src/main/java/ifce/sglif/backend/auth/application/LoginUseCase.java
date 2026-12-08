package ifce.sglif.backend.auth.application;

import ifce.sglif.backend.auditoria.application.RegistrarAuditoriaUseCase;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.auth.domain.RefreshToken;
import ifce.sglif.backend.auth.domain.RefreshTokenRepository;
import ifce.sglif.backend.auth.infrastructure.JwtTokenProvider;
import ifce.sglif.backend.shared.domain.ForbiddenDomainException;
import ifce.sglif.backend.shared.domain.UnauthorizedDomainException;
import ifce.sglif.backend.shared.infrastructure.ClientIpResolver;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoginUseCase {

    private static final String INVALID_CREDENTIALS_MSG = "Usuário ou senha inválidos";
    private static final String INACTIVE_USER_MSG = "Sua conta encontra-se inativa. Procure a administração.";

    private final UsuarioRepository usuarioRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final RegistrarAuditoriaUseCase registrarAuditoriaUseCase;
    private final ClientIpResolver clientIpResolver;
    private final Clock clock;

    public LoginUseCase(
            UsuarioRepository usuarioRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordEncoder passwordEncoder,
            JwtTokenProvider jwtTokenProvider,
            RegistrarAuditoriaUseCase registrarAuditoriaUseCase,
            ClientIpResolver clientIpResolver,
            Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenProvider = jwtTokenProvider;
        this.registrarAuditoriaUseCase = registrarAuditoriaUseCase;
        this.clientIpResolver = clientIpResolver;
        this.clock = clock;
    }

    @Transactional
    public AuthResult executar(String login, String senha) {
        if (login == null || login.isBlank() || senha == null || senha.isBlank()) {
            throw new UnauthorizedDomainException("INVALID_CREDENTIALS", INVALID_CREDENTIALS_MSG);
        }

        Usuario usuario = usuarioRepository.buscarPorEmailOuMatricula(login.trim())
                .orElseThrow(() -> new UnauthorizedDomainException("INVALID_CREDENTIALS", INVALID_CREDENTIALS_MSG));

        if (!passwordEncoder.matches(senha, usuario.getSenhaHash())) {
            throw new UnauthorizedDomainException("INVALID_CREDENTIALS", INVALID_CREDENTIALS_MSG);
        }

        if (!usuario.estaAtivo()) {
            throw new ForbiddenDomainException("USER_INACTIVE", INACTIVE_USER_MSG);
        }

        Instant agora = Instant.now(clock);
        String ipOrigem = clientIpResolver.resolveCurrentIp();
        String accessToken = jwtTokenProvider.gerarAccessToken(usuario, agora);
        String rawRefreshToken = jwtTokenProvider.gerarRefreshTokenOpaco();
        String tokenHash = jwtTokenProvider.hashToken(rawRefreshToken);

        RefreshToken refreshToken = RefreshToken.criar(
                usuario.getId(),
                tokenHash,
                agora,
                jwtTokenProvider.calcularExpiracaoRefresh(agora),
                ipOrigem);
        refreshTokenRepository.salvar(refreshToken);

        registrarAuditoriaUseCase.registrar(
                usuario.getId(),
                AcaoAuditoria.LOGIN,
                "USUARIO",
                usuario.getId(),
                Map.of("perfil", usuario.getPerfilAcesso().name()),
                ipOrigem);

        return new AuthResult(
                accessToken,
                "Bearer",
                jwtTokenProvider.getAccessTokenExpiresInSeconds(),
                rawRefreshToken,
                jwtTokenProvider.getRefreshTokenExpiresInSeconds(),
                UsuarioResumo.from(usuario));
    }
}
