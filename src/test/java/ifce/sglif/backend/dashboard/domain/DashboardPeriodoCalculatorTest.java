package ifce.sglif.backend.dashboard.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class DashboardPeriodoCalculatorTest {

    private static final Clock FIXED_CLOCK =
            Clock.fixed(Instant.parse("2026-12-08T15:00:00Z"), ZoneOffset.UTC);

    @Test
    void deveConstruirJanelasTemporaisEValidarIntervaloPersonalizado() {
        DashboardFiltro semanal = DashboardPeriodoCalculator.construirFiltro(
                PeriodoDashboard.SEMANAL, null, null, " Bloco A ", "", null, FIXED_CLOCK);
        assertThat(semanal.inicio()).isEqualTo(Instant.parse("2026-12-02T00:00:00Z"));
        assertThat(semanal.fim()).isEqualTo(Instant.parse("2026-12-08T15:00:00Z"));
        assertThat(semanal.bloco()).isEqualTo("Bloco A");
        assertThat(semanal.categoriaEquipamento()).isNull();

        DashboardFiltro todos = DashboardPeriodoCalculator.construirFiltro(
                PeriodoDashboard.TODOS, null, null, null, null, null, FIXED_CLOCK);
        assertThat(todos.inicio()).isNull();
        assertThat(todos.fim()).isNull();

        DashboardFiltro personalizado = DashboardPeriodoCalculator.construirFiltro(
                PeriodoDashboard.PERSONALIZADO,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 30),
                null,
                null,
                null,
                FIXED_CLOCK);
        assertThat(personalizado.inicio()).isEqualTo(Instant.parse("2026-11-01T00:00:00Z"));
        assertThat(personalizado.fim()).isEqualTo(Instant.parse("2026-11-30T23:59:59.999Z"));

        assertThatThrownBy(() -> DashboardPeriodoCalculator.construirFiltro(
                PeriodoDashboard.PERSONALIZADO,
                LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 1),
                null, null, null, FIXED_CLOCK))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("igual ou posterior");

        assertThatThrownBy(() -> DashboardPeriodoCalculator.construirFiltro(
                PeriodoDashboard.PERSONALIZADO, null, LocalDate.of(2026, 12, 1),
                null, null, null, FIXED_CLOCK))
                .isInstanceOf(BusinessRuleException.class);
    }
}
