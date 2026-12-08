package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.auditoria.application.AuditableResource;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteView;
import java.util.Map;

public record VinculoAuditableResult(
        VinculoDocenteView vinculo,
        AcaoAuditoria overrideAcao,
        Map<String, Object> detalhes) implements AuditableResource {

    @Override
    public Long auditableId() {
        return vinculo.id();
    }

    @Override
    public AcaoAuditoria resolveAcao(AcaoAuditoria defaultAcao) {
        return overrideAcao != null ? overrideAcao : defaultAcao;
    }

    @Override
    public Map<String, Object> auditableDetalhes() {
        return detalhes;
    }
}
