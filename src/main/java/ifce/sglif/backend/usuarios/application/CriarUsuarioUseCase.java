package ifce.sglif.backend.usuarios.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.shared.application.UsuarioCadastradoEvent;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceConflictException;
import ifce.sglif.backend.usuarios.domain.EmailInstitucional;
import ifce.sglif.backend.usuarios.domain.MatriculaSiape;
import ifce.sglif.backend.usuarios.domain.NomeCompleto;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CriarUsuarioUseCase {

    private static final String DUPLICATE_MSG =
            "Dados duplicados: Já existe um usuário cadastrado com este e-mail/matrícula";

    private final UsuarioRepository usuarioRepository;
    private final UsuariosProperties usuariosProperties;
    private final PasswordEncoder passwordEncoder;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public CriarUsuarioUseCase(
            UsuarioRepository usuarioRepository,
            UsuariosProperties usuariosProperties,
            PasswordEncoder passwordEncoder,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.usuariosProperties = usuariosProperties;
        this.passwordEncoder = passwordEncoder;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.INSERT, entidade = "USUARIO")
    public UsuarioAuditableResult executar(Command command) {
        if (command.senha() == null || command.senha().length() < 8) {
            throw new BusinessRuleException("INVALID_PASSWORD", "Senha deve possuir pelo menos 8 caracteres.");
        }

        NomeCompleto nome = new NomeCompleto(command.nomeCompleto());
        MatriculaSiape matricula = new MatriculaSiape(command.matriculaSiape());
        EmailInstitucional email = EmailInstitucional.of(
                command.emailInstitucional(),
                usuariosProperties.allowedEmailDomains());

        if (usuarioRepository.existePorEmail(email.valor())
                || usuarioRepository.existePorMatricula(matricula.valor())) {
            throw new ResourceConflictException("USER_DUPLICATE", DUPLICATE_MSG);
        }

        String senhaHash = passwordEncoder.encode(command.senha());
        Usuario salvo = usuarioRepository.salvar(Usuario.criar(
                nome,
                matricula,
                email,
                senhaHash,
                command.perfilAcesso(),
                Instant.now(clock)));

        eventPublisher.publishEvent(new UsuarioCadastradoEvent(
                salvo.getId(),
                salvo.getNomeCompleto().valor(),
                salvo.getEmailInstitucional().valor(),
                salvo.getPerfilAcesso().name(),
                false));

        return new UsuarioAuditableResult(
                UsuarioResumo.from(salvo),
                AcaoAuditoria.INSERT,
                Map.of("perfil", salvo.getPerfilAcesso().name()));
    }

    public record Command(
            String nomeCompleto,
            String matriculaSiape,
            String emailInstitucional,
            PerfilAcesso perfilAcesso,
            String senha) {
    }
}
