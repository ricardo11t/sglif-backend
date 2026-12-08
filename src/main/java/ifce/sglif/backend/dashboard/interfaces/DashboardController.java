package ifce.sglif.backend.dashboard.interfaces;

import ifce.sglif.backend.chamados.domain.TipoChamado;
import ifce.sglif.backend.dashboard.application.ConsultarDashboardUseCase;
import ifce.sglif.backend.dashboard.domain.PeriodoDashboard;
import java.time.LocalDate;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class DashboardController {

    private final ConsultarDashboardUseCase consultarDashboardUseCase;

    public DashboardController(ConsultarDashboardUseCase consultarDashboardUseCase) {
        this.consultarDashboardUseCase = consultarDashboardUseCase;
    }

    @GetMapping("/metricas")
    public DashboardMetricasResponse metricas(
            @RequestParam(defaultValue = "MENSAL") PeriodoDashboard periodo,
            @RequestParam(required = false) LocalDate dataInicio,
            @RequestParam(required = false) LocalDate dataFim,
            @RequestParam(required = false) String bloco,
            @RequestParam(required = false) String categoriaEquipamento,
            @RequestParam(required = false) TipoChamado tipoChamado) {
        String tipoStr = tipoChamado != null ? tipoChamado.name() : null;
        return DashboardMetricasResponse.from(consultarDashboardUseCase.consultarMetricas(
                periodo, dataInicio, dataFim, bloco, categoriaEquipamento, tipoStr));
    }

    @GetMapping("/filtros")
    public DashboardFiltrosResponse filtros() {
        return DashboardFiltrosResponse.from(consultarDashboardUseCase.listarFiltros());
    }
}
