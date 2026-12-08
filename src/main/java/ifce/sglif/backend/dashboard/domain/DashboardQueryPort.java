package ifce.sglif.backend.dashboard.domain;

public interface DashboardQueryPort {

    DashboardMetricasView calcularMetricas(DashboardFiltro filtro);

    DashboardFiltrosView listarFiltrosDisponiveis();
}
