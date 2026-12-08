package ifce.sglif.backend.checklists.domain;

import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;

public record ItemAfericaoLaboratorioView(
        Long idEquipamento,
        String numeroPatrimonio,
        String tagInterna,
        String categoria,
        String fabricanteModelo,
        StatusOperacionalEquipamento statusOperacional,
        boolean avaliavel,
        String motivoBloqueio) {
}
