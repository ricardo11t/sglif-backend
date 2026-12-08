package ifce.sglif.backend.usuarios.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.shared.domain.ResourceConflictException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AtualizarUsuarioUseCase {

    private static final String DUPLICATE_MSG =
            "Dados duplicados: Já existe um usuário cadastrado com este e-mail/matrícula";

    private final UsuarioRepository usuarioRepository;
    private final UsuariosProperties usuariosProperties;
    private final Clock clock;

    public AtualizarUsuarioUseCase(
            UsuarioRepository usuarioRepository,
            UsuariosProperties usuariosProperties,
            Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.usuariosProperties = usuariosProperties;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "USUARIO")
    public UsuarioAuditableResult executar(Long idUsuario, Command command) {
        Usuario usuario = usuarioRepository.buscarPorId(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Usuário não encontrado."));

        NomeCompleto nome = new NomeCompleto(command.nomeCompleto());
        MatriculaSiape matricula = new MatriculaSiape(command.matriculaSiape());
        EmailInstitucional email = EmailInstitucional.of(
                command.emailInstitucional(),
                usuariosProperties.allowedEmailDomains());

        if (usuarioRepository.existePorEmailOutroId(email.valor(), idUsuario)
                || usuarioRepository.existePorMatriculaOutroId(matricula.valor(), idUsuario)) {
            throw new ResourceConflictException("USER_DUPLICATE", DUPLICATE_MSG);
        }

        usuario.atualizarDados(nome, matricula, email, command.perfilAcesso(), Instant.now(clock));
        Usuario salvo = usuarioRepository.salvar(usuario);

        return new UsuarioAuditableResult(
                UsuarioResumo.from(salvo),
                AcaoAuditoria.UPDATE,
                Map.of("perfil", salvo.getPerfilAcesso().name()));
    }

    public record Command(
            String nomeCompleto,
            String matriculaSiape,
            String emailInstitucional,
            PerfilAcesso perfilAcesso) {
    }
}
