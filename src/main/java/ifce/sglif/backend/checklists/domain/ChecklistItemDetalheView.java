package ifce.sglif.backend.checklists.domain;

public record ChecklistItemDetalheView(
        Long id,
        Long idEquipamento,
        String numeroPatrimonio,
        String tagInterna,
        String categoriaEquipamento,
        String fabricanteModelo,
        StatusItemChecklist statusAvaliado,
        String observacaoTecnica) {
}
