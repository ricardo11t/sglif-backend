package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.auditoria.application.AuditableResource;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.laboratorios.domain.DisciplinaView;
import java.util.Map;

public record DisciplinaAuditableResult(
        DisciplinaView disciplina,
        AcaoAuditoria overrideAcao,
        Map<String, Object> detalhes) implements AuditableResource {

    @Override
    public Long auditableId() {
        return disciplina.id();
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
