package ifce.sglif.backend.auth.infrastructure;

import ifce.sglif.backend.usuarios.application.UsuariosProperties;
import ifce.sglif.backend.usuarios.domain.EmailInstitucional;
import ifce.sglif.backend.usuarios.domain.MatriculaSiape;
import ifce.sglif.backend.usuarios.domain.NomeCompleto;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import java.time.Clock;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotent initializer that provisions the initial ADMINISTRADOR account from environment properties
 * when no active administrator exists in the database.
 */
@Component
public class AdminBootstrapInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapInitializer.class);

    private final BootstrapAdminProperties properties;
    private final UsuariosProperties usuariosProperties;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public AdminBootstrapInitializer(
            BootstrapAdminProperties properties,
            UsuariosProperties usuariosProperties,
            UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder,
            Clock clock) {
        this.properties = properties;
        this.usuariosProperties = usuariosProperties;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!properties.enabled()) {
            return;
        }
        if (usuarioRepository.existeAdministradorAtivo()) {
            return;
        }
        if (properties.password() == null || properties.password().isBlank()) {
            log.warn("Bootstrap do administrador ativo, porém SGLIF_BOOTSTRAP_ADMIN_PASSWORD não foi informado; pulando criação.");
            return;
        }
        if (properties.password().length() < 8) {
            throw new IllegalStateException("SGLIF_BOOTSTRAP_ADMIN_PASSWORD deve possuir pelo menos 8 caracteres.");
        }

        NomeCompleto nome = new NomeCompleto(properties.nome());
        MatriculaSiape matricula = new MatriculaSiape(properties.matricula());
        EmailInstitucional email = EmailInstitucional.of(
                properties.email(),
                usuariosProperties.allowedEmailDomains());

        if (usuarioRepository.existePorEmail(email.valor())
                || usuarioRepository.existePorMatricula(matricula.valor())) {
            log.warn("Usuário bootstrap já existe por e-mail ou matrícula; nenhuma conta criada.");
            return;
        }

        Usuario admin = Usuario.criar(
                nome,
                matricula,
                email,
                passwordEncoder.encode(properties.password()),
                PerfilAcesso.ADMINISTRADOR,
                Instant.now(clock));
        usuarioRepository.salvar(admin);
        log.info("Administrador inicial provisionado com sucesso: matricula={}", matricula.valor());
    }
}
