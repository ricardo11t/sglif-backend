package ifce.sglif.backend.usuarios.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import ifce.sglif.backend.usuarios.domain.SessaoRevogacaoPort;
import ifce.sglif.backend.usuarios.domain.StatusConta;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlterarStatusUsuarioUseCase {

    private final UsuarioRepository usuarioRepository;
    private final SessaoRevogacaoPort sessaoRevogacaoPort;
    private final CurrentActorProvider currentActorProvider;
    private final Clock clock;

    public AlterarStatusUsuarioUseCase(
            UsuarioRepository usuarioRepository,
            SessaoRevogacaoPort sessaoRevogacaoPort,
            CurrentActorProvider currentActorProvider,
            Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.sessaoRevogacaoPort = sessaoRevogacaoPort;
        this.currentActorProvider = currentActorProvider;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "USUARIO")
    public UsuarioAuditableResult executar(Long idUsuario, StatusConta novoStatus) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        if (novoStatus == StatusConta.INATIVO && actor.idUsuario().equals(idUsuario)) {
            throw new BusinessRuleException(
                    "SELF_INACTIVATION_FORBIDDEN",
                    "Não é permitido inativar a própria conta administrativa em uso.");
        }

        Usuario usuario = usuarioRepository.buscarPorId(idUsuario)
                .orElseThrow(() -> new ResourceNotFoundException("USER_NOT_FOUND", "Usuário não encontrado."));

        Instant agora = Instant.now(clock);
        AcaoAuditoria acao;
        if (novoStatus == StatusConta.INATIVO) {
            usuario.inativar(agora);
            sessaoRevogacaoPort.revogarTodasDoUsuario(idUsuario, agora);
            acao = AcaoAuditoria.SOFT_DELETE;
        } else {
            usuario.ativar(agora);
            acao = AcaoAuditoria.UPDATE;
        }

        Usuario salvo = usuarioRepository.salvar(usuario);
        return new UsuarioAuditableResult(
                UsuarioResumo.from(salvo),
                acao,
                Map.of("statusConta", novoStatus.name()));
    }
}
