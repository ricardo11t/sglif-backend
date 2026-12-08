package ifce.sglif.backend.auth.application;

import ifce.sglif.backend.auditoria.application.RegistrarAuditoriaUseCase;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.auth.domain.TokenPrimeiroAcesso;
import ifce.sglif.backend.auth.domain.TokenPrimeiroAcessoRepository;
import ifce.sglif.backend.shared.application.EmailSenderPort;
import ifce.sglif.backend.shared.application.HomologEnvironmentPort;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.infrastructure.ClientIpResolver;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PrimeiroAcessoUseCase {

    private static final int VALIDADE_MINUTOS = 15;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();
    private static final HexFormat HEX_FORMAT = HexFormat.of();

    private final UsuarioRepository usuarioRepository;
    private final TokenPrimeiroAcessoRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailSenderPort emailSenderPort;
    private final HomologEnvironmentPort homologEnvironmentPort;
    private final RegistrarAuditoriaUseCase registrarAuditoriaUseCase;
    private final ClientIpResolver clientIpResolver;
    private final Clock clock;

    public PrimeiroAcessoUseCase(
            UsuarioRepository usuarioRepository,
            TokenPrimeiroAcessoRepository tokenRepository,
            PasswordEncoder passwordEncoder,
            EmailSenderPort emailSenderPort,
            HomologEnvironmentPort homologEnvironmentPort,
            RegistrarAuditoriaUseCase registrarAuditoriaUseCase,
            ClientIpResolver clientIpResolver,
            Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.tokenRepository = tokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.emailSenderPort = emailSenderPort;
        this.homologEnvironmentPort = homologEnvironmentPort;
        this.registrarAuditoriaUseCase = registrarAuditoriaUseCase;
        this.clientIpResolver = clientIpResolver;
        this.clock = clock;
    }

    @Transactional
    public SolicitarCodigoResult solicitarCodigo(String emailInstitucional, String matriculaSiape) {
        Usuario usuario = localizarUsuarioElegivel(emailInstitucional, matriculaSiape);
        Instant agora = Instant.now(clock);

        tokenRepository.revogarPendentesPorUsuario(usuario.getId(), agora);

        String codigo = String.format(Locale.ROOT, "%06d", SECURE_RANDOM.nextInt(1_000_000));
        String codigoHash = sha256(codigo);
        Instant expiraEm = agora.plus(Duration.ofMinutes(VALIDADE_MINUTOS));

        tokenRepository.salvar(TokenPrimeiroAcesso.criar(usuario.getId(), codigoHash, expiraEm, agora));

        emailSenderPort.enviarCodigoPrimeiroAcesso(
                usuario.getEmailInstitucional().valor(),
                usuario.getNomeCompleto().valor(),
                codigo,
                VALIDADE_MINUTOS);

        registrarAuditoriaUseCase.registrar(
                usuario.getId(),
                AcaoAuditoria.UPDATE,
                "USUARIO",
                usuario.getId(),
                Map.of("operacao", "SOLICITACAO_PRIMEIRO_ACESSO"),
                clientIpResolver.resolveCurrentIp());

        String previewHomolog = homologEnvironmentPort.isHomologActive() ? codigo : null;
        return new SolicitarCodigoResult(
                "Código de confirmação enviado para " + mascararEmail(usuario.getEmailInstitucional().valor()) + ".",
                VALIDADE_MINUTOS,
                previewHomolog);
    }

    @Transactional(noRollbackFor = BusinessRuleException.class)
    public void validarCodigo(String emailInstitucional, String matriculaSiape, String codigo) {
        Usuario usuario = localizarUsuarioElegivel(emailInstitucional, matriculaSiape);
        Instant agora = Instant.now(clock);
        TokenPrimeiroAcesso token = buscarTokenPendente(usuario.getId());
        verificarCodigoComTentativas(token, codigo, agora);
    }

    @Transactional(noRollbackFor = BusinessRuleException.class)
    public void ativarConta(String emailInstitucional, String matriculaSiape, String codigo, String novaSenha) {
        if (novaSenha == null || novaSenha.length() < 8) {
            throw new BusinessRuleException(
                    "INVALID_NEW_PASSWORD",
                    "A senha deve possuir no mínimo 8 caracteres.");
        }

        Usuario usuario = localizarUsuarioElegivel(emailInstitucional, matriculaSiape);
        Instant agora = Instant.now(clock);
        TokenPrimeiroAcesso token = buscarTokenPendente(usuario.getId());
        verificarCodigoComTentativas(token, codigo, agora);

        token.marcarComoUsado(agora);
        tokenRepository.salvar(token);

        usuario.alterarSenhaHash(passwordEncoder.encode(novaSenha), agora);
        usuario.ativar(agora);
        usuarioRepository.salvar(usuario);

        registrarAuditoriaUseCase.registrar(
                usuario.getId(),
                AcaoAuditoria.UPDATE,
                "USUARIO",
                usuario.getId(),
                Map.of("operacao", "ATIVACAO_PRIMEIRO_ACESSO"),
                clientIpResolver.resolveCurrentIp());
    }

    private Usuario localizarUsuarioElegivel(String emailInstitucional, String matriculaSiape) {
        String emailLimpo = emailInstitucional == null ? "" : emailInstitucional.trim().toLowerCase(Locale.ROOT);
        String matriculaLimpa = matriculaSiape == null ? "" : matriculaSiape.trim();
        if (emailLimpo.isEmpty() || matriculaLimpa.isEmpty()) {
            throw new BusinessRuleException(
                    "FIRST_ACCESS_INVALID_DATA",
                    "Informe o e-mail institucional e a matrícula/SIAPE.");
        }

        Usuario usuario = usuarioRepository.buscarPorEmailOuMatricula(emailLimpo)
                .filter(u -> u.getEmailInstitucional().valor().equalsIgnoreCase(emailLimpo)
                        && u.getMatriculaSiape().valor().equalsIgnoreCase(matriculaLimpa))
                .orElseThrow(() -> new BusinessRuleException(
                        "FIRST_ACCESS_USER_NOT_FOUND",
                        "Não encontramos um cadastro pendente de ativação com este e-mail institucional e matrícula."));

        if (usuario.estaAtivo()) {
            throw new BusinessRuleException(
                    "FIRST_ACCESS_ALREADY_ACTIVE",
                    "Esta conta já está ativa. Utilize a tela de login para entrar.");
        }
        return usuario;
    }

    private TokenPrimeiroAcesso buscarTokenPendente(Long idUsuario) {
        return tokenRepository.buscarMaisRecentePendentePorUsuario(idUsuario)
                .orElseThrow(() -> new BusinessRuleException(
                        "FIRST_ACCESS_CODE_NOT_FOUND",
                        "Nenhum código ativo encontrado. Solicite um novo código de confirmação."));
    }

    private void verificarCodigoComTentativas(TokenPrimeiroAcesso token, String codigo, Instant agora) {
        String limpo = codigo == null ? "" : codigo.trim();
        if (!limpo.matches("\\d{6}")) {
            token.registrarTentativaInvalida(agora);
            tokenRepository.salvar(token);
            throw new BusinessRuleException("FIRST_ACCESS_INVALID_CODE", "Código de confirmação inválido.");
        }
        boolean valido = token.validarHash(sha256(limpo), agora);
        if (!valido) {
            token.registrarTentativaInvalida(agora);
            tokenRepository.salvar(token);
            throw new BusinessRuleException("FIRST_ACCESS_INVALID_CODE", "Código de confirmação incorreto.");
        }
    }

    private String sha256(String valor) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HEX_FORMAT.formatHex(md.digest(valor.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 indisponível na JVM.", ex);
        }
    }

    private String mascararEmail(String email) {
        int at = email.indexOf('@');
        if (at <= 2) {
            return email;
        }
        return email.substring(0, 2) + "***" + email.substring(at);
    }

    public record SolicitarCodigoResult(
            String mensagem,
            int validadeMinutos,
            String codigoPreviewHomolog) {
    }
}
