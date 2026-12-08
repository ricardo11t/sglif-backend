package ifce.sglif.backend.auditoria.infrastructure;

import ifce.sglif.backend.auditoria.application.AuditableResource;
import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.application.RegistrarAuditoriaUseCase;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.infrastructure.ClientIpResolver;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Transversal AOP aspect capturing authenticated operations into append-only {@code log_auditoria} (RF-11, RF-22).
 * Order 200 runs inside {@code @Transactional} (order 100) so missing actor or persistence errors roll back cleanly.
 */
@Aspect
@Component
@Order(200)
public class AuditoriaAspect {

    private final CurrentActorProvider currentActorProvider;
    private final ClientIpResolver clientIpResolver;
    private final RegistrarAuditoriaUseCase registrarAuditoriaUseCase;

    public AuditoriaAspect(
            CurrentActorProvider currentActorProvider,
            ClientIpResolver clientIpResolver,
            RegistrarAuditoriaUseCase registrarAuditoriaUseCase) {
        this.currentActorProvider = currentActorProvider;
        this.clientIpResolver = clientIpResolver;
        this.registrarAuditoriaUseCase = registrarAuditoriaUseCase;
    }

    @AfterReturning(pointcut = "@annotation(auditavel)", returning = "result")
    public void afterAuditedOperation(Auditavel auditavel, Object result) {
        if (!(result instanceof AuditableResource auditable)) {
            throw new IllegalStateException("Método anotado com @Auditavel deve retornar AuditableResource");
        }
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        AcaoAuditoria acaoEfetiva = auditable.resolveAcao(auditavel.acao());
        String ip = clientIpResolver.resolveCurrentIp();
        registrarAuditoriaUseCase.registrar(
                actor.idUsuario(),
                acaoEfetiva,
                auditavel.entidade(),
                auditable.auditableId(),
                auditable.auditableDetalhes(),
                ip);
    }
}
