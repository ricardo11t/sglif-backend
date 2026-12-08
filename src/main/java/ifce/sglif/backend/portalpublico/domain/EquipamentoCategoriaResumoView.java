package ifce.sglif.backend.portalpublico.domain;

public record EquipamentoCategoriaResumoView(
        String categoria,
        int quantidadeTotal,
        int quantidadeOperacional,
        int quantidadeComDefeito,
        int quantidadeEmManutencao) {
}
