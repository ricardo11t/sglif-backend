package ifce.sglif.backend.checklists.interfaces;

import ifce.sglif.backend.checklists.domain.ChecklistItemDetalheView;
import ifce.sglif.backend.checklists.domain.StatusItemChecklist;

public record ChecklistItemDetalheResponse(
        Long id,
        Long idEquipamento,
        String numeroPatrimonio,
        String tagInterna,
        String categoriaEquipamento,
        String fabricanteModelo,
        StatusItemChecklist statusAvaliado,
        String observacaoTecnica) {

    public static ChecklistItemDetalheResponse from(ChecklistItemDetalheView view) {
        return new ChecklistItemDetalheResponse(
                view.id(),
                view.idEquipamento(),
                view.numeroPatrimonio(),
                view.tagInterna(),
                view.categoriaEquipamento(),
                view.fabricanteModelo(),
                view.statusAvaliado(),
                view.observacaoTecnica());
    }
}
