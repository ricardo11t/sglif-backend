package ifce.sglif.backend.auditoria.application;

import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface Auditavel {

    AcaoAuditoria acao();

    String entidade();
}
