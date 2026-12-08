package ifce.sglif.backend.dashboard.domain;

import java.time.LocalDate;

public record SerieTemporalChamadosView(
        LocalDate data,
        long abertos,
        long concluidos) {
}
