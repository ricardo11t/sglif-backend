package ifce.sglif.backend.checklists.application;

import ifce.sglif.backend.auditoria.application.AuditableResource;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.checklists.domain.ChecklistDetalheView;
import java.util.List;
import java.util.Map;

public record ChecklistAuditableResult(
        ChecklistDetalheView checklist,
        int quantidadeFalhas,
        String mensagemPopUpFalhas,
        List<Long> equipamentosComDefeitoIds,
        Map<String, Object> detalhes) implements AuditableResource {

    @Override
    public Long auditableId() {
        return checklist.id();
    }

    @Override
    public AcaoAuditoria resolveAcao(AcaoAuditoria defaultAcao) {
        return defaultAcao;
    }

    @Override
    public Map<String, Object> auditableDetalhes() {
        return detalhes;
    }
}
