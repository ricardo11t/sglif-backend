package ifce.sglif.backend.auditoria.application;

import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import java.util.Map;

/**
 * Implemented by use-case outputs audited automatically by {@link Auditavel}.
 */
public interface AuditableResource {

    Long auditableId();

    default AcaoAuditoria resolveAcao(AcaoAuditoria defaultAcao) {
        return defaultAcao;
    }

    default Map<String, Object> auditableDetalhes() {
        return null;
    }
}
