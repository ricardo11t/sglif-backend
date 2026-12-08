package ifce.sglif.backend.dashboard.domain;

import java.time.Instant;

public record DashboardFiltro(
        PeriodoDashboard periodo,
        Instant inicio,
        Instant fim,
        String bloco,
        String categoriaEquipamento,
        String tipoChamado) {
}
