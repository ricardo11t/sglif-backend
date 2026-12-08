package ifce.sglif.backend.checklists.interfaces;

import ifce.sglif.backend.checklists.application.ChecklistAuditableResult;
import java.util.List;

public record ChecklistRegistradoResponse(
        ChecklistDetalheResponse checklist,
        int quantidadeFalhas,
        String mensagemPopUpFalhas,
        List<Long> equipamentosComDefeitoIds) {

    public static ChecklistRegistradoResponse from(ChecklistAuditableResult result) {
        return new ChecklistRegistradoResponse(
                ChecklistDetalheResponse.from(result.checklist()),
                result.quantidadeFalhas(),
                result.mensagemPopUpFalhas(),
                result.equipamentosComDefeitoIds());
    }
}
