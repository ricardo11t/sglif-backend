package ifce.sglif.backend.checklists.interfaces;

import ifce.sglif.backend.checklists.domain.ItemAfericaoLaboratorioView;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;

public record ItemAfericaoLaboratorioResponse(
        Long idEquipamento,
        String numeroPatrimonio,
        String tagInterna,
        String categoria,
        String fabricanteModelo,
        StatusOperacionalEquipamento statusOperacional,
        boolean avaliavel,
        String motivoBloqueio) {

    public static ItemAfericaoLaboratorioResponse from(ItemAfericaoLaboratorioView view) {
        return new ItemAfericaoLaboratorioResponse(
                view.idEquipamento(),
                view.numeroPatrimonio(),
                view.tagInterna(),
                view.categoria(),
                view.fabricanteModelo(),
                view.statusOperacional(),
                view.avaliavel(),
                view.motivoBloqueio());
    }
}
