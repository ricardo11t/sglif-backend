package ifce.sglif.backend.dashboard.application;

import ifce.sglif.backend.dashboard.domain.DashboardFiltro;
import ifce.sglif.backend.dashboard.domain.DashboardFiltrosView;
import ifce.sglif.backend.dashboard.domain.DashboardMetricasView;
import ifce.sglif.backend.dashboard.domain.DashboardPeriodoCalculator;
import ifce.sglif.backend.dashboard.domain.DashboardQueryPort;
import ifce.sglif.backend.dashboard.domain.PeriodoDashboard;
import java.time.Clock;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarDashboardUseCase {

    private final DashboardQueryPort queryPort;
    private final Clock clock;

    public ConsultarDashboardUseCase(DashboardQueryPort queryPort, Clock clock) {
        this.queryPort = queryPort;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public DashboardMetricasView consultarMetricas(
            PeriodoDashboard periodo,
            LocalDate dataInicio,
            LocalDate dataFim,
            String bloco,
            String categoriaEquipamento,
            String tipoChamado) {
        DashboardFiltro filtro = DashboardPeriodoCalculator.construirFiltro(
                periodo, dataInicio, dataFim, bloco, categoriaEquipamento, tipoChamado, clock);
        return queryPort.calcularMetricas(filtro);
    }

    @Transactional(readOnly = true)
    public DashboardFiltrosView listarFiltros() {
        return queryPort.listarFiltrosDisponiveis();
    }
}
