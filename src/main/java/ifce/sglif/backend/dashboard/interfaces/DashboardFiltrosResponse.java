package ifce.sglif.backend.dashboard.interfaces;

import ifce.sglif.backend.dashboard.domain.DashboardFiltrosView;
import java.util.List;

public record DashboardFiltrosResponse(
        List<String> blocos,
        List<String> categoriasEquipamentos) {

    public static DashboardFiltrosResponse from(DashboardFiltrosView view) {
        return new DashboardFiltrosResponse(view.blocos(), view.categoriasEquipamentos());
    }
}
