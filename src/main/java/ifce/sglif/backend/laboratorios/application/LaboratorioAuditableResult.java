package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.auditoria.application.AuditableResource;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.laboratorios.domain.LaboratorioResumo;
import java.util.Map;

public record LaboratorioAuditableResult(
        LaboratorioResumo laboratorio,
        AcaoAuditoria overrideAcao,
        Map<String, Object> detalhes) implements AuditableResource {

    public LaboratorioAuditableResult(LaboratorioResumo laboratorio) {
        this(laboratorio, null, null);
    }

    @Override
    public Long auditableId() {
        return laboratorio.id();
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
