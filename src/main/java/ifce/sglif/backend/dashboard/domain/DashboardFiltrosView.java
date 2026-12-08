package ifce.sglif.backend.dashboard.domain;

import java.util.List;

public record DashboardFiltrosView(
        List<String> blocos,
        List<String> categoriasEquipamentos) {
}
