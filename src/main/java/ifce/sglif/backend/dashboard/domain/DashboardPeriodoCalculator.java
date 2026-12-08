package ifce.sglif.backend.dashboard.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Objects;

public final class DashboardPeriodoCalculator {

    private DashboardPeriodoCalculator() {
    }

    public static DashboardFiltro construirFiltro(
            PeriodoDashboard periodo,
            LocalDate dataInicio,
            LocalDate dataFim,
            String bloco,
            String categoriaEquipamento,
            String tipoChamado,
            Clock clock) {
        Objects.requireNonNull(clock, "clock obrigatório");
        PeriodoDashboard efetivo = periodo != null ? periodo : PeriodoDashboard.MENSAL;
        Instant agora = clock.instant();
        LocalDate hoje = LocalDate.now(clock);

        Instant inicio;
        Instant fim;

        switch (efetivo) {
            case SEMANAL -> {
                inicio = hoje.minusDays(6).atStartOfDay(ZoneOffset.UTC).toInstant();
                fim = agora;
            }
            case MENSAL -> {
                inicio = hoje.minusDays(29).atStartOfDay(ZoneOffset.UTC).toInstant();
                fim = agora;
            }
            case TRIMESTRAL -> {
                inicio = hoje.minusDays(89).atStartOfDay(ZoneOffset.UTC).toInstant();
                fim = agora;
            }
            case ANUAL -> {
                inicio = hoje.minusDays(364).atStartOfDay(ZoneOffset.UTC).toInstant();
                fim = agora;
            }
            case PERSONALIZADO -> {
                if (dataInicio == null || dataFim == null) {
                    throw new BusinessRuleException(
                            "PERIODO_OBRIGATORIO",
                            "Informe as datas inicial e final para filtro personalizado.");
                }
                if (dataFim.isBefore(dataInicio)) {
                    throw new BusinessRuleException(
                            "PERIODO_INVALIDO",
                            "A data final deve ser igual ou posterior à data inicial.");
                }
                inicio = dataInicio.atStartOfDay(ZoneOffset.UTC).toInstant();
                fim = dataFim.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().minusMillis(1);
            }
            case TODOS -> {
                inicio = null;
                fim = null;
            }
            default -> throw new IllegalStateException("Período inesperado: " + efetivo);
        }

        return new DashboardFiltro(
                efetivo,
                inicio,
                fim,
                normalize(bloco),
                normalize(categoriaEquipamento),
                normalize(tipoChamado));
    }

    private static String normalize(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
