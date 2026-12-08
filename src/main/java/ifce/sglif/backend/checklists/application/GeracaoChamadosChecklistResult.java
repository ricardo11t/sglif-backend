package ifce.sglif.backend.checklists.application;

import ifce.sglif.backend.auditoria.application.AuditableResource;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import java.util.List;
import java.util.Map;

public record GeracaoChamadosChecklistResult(
        Long checklistId,
        List<ChamadoGeradoResumo> chamadosCriados,
        List<Long> equipamentosIgnoradosJaAbertos,
        Map<String, Object> detalhes) implements AuditableResource {

    @Override
    public Long auditableId() {
        return checklistId;
    }

    @Override
    public AcaoAuditoria resolveAcao(AcaoAuditoria defaultAcao) {
        return defaultAcao;
    }

    @Override
    public Map<String, Object> auditableDetalhes() {
        return detalhes;
    }

    public record ChamadoGeradoResumo(
            Long idChamado,
            String protocolo,
            Long idEquipamento,
            String identificacaoEquipamento) {
    }
}
