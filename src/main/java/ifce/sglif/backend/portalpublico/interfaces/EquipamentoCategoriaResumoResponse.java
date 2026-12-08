package ifce.sglif.backend.portalpublico.interfaces;

import ifce.sglif.backend.portalpublico.domain.EquipamentoCategoriaResumoView;

public record EquipamentoCategoriaResumoResponse(
        String categoria,
        int quantidadeTotal,
        int quantidadeOperacional,
        int quantidadeComDefeito,
        int quantidadeEmManutencao) {

    public static EquipamentoCategoriaResumoResponse from(EquipamentoCategoriaResumoView view) {
        return new EquipamentoCategoriaResumoResponse(
                view.categoria(),
                view.quantidadeTotal(),
                view.quantidadeOperacional(),
                view.quantidadeComDefeito(),
                view.quantidadeEmManutencao());
    }
}
