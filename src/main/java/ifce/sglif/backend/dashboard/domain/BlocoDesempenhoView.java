package ifce.sglif.backend.dashboard.domain;

public record BlocoDesempenhoView(
        String bloco,
        long totalChamados,
        long abertos,
        long concluidos,
        double tmaMedioHoras,
        double mttrMedioHoras) {
}
