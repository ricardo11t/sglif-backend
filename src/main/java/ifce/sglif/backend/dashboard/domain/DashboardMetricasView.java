package ifce.sglif.backend.dashboard.domain;

import java.util.List;

public record DashboardMetricasView(
        boolean semDados,
        String mensagemEstadoVazio,
        long totalChamados,
        long chamadosAbertos,
        long chamadosEmAtendimento,
        long chamadosAguardandoInformacao,
        long chamadosConcluidos,
        long chamadosCancelados,
        double tmaMedioHoras,
        long tmaMedioSegundos,
        double tempoTriagemMedioMinutos,
        long tempoTriagemMedioSegundos,
        double mttrMedioHoras,
        long mttrMedioSegundos,
        double tempoPausadoMedioHoras,
        long osFinalizadasCount,
        long chamadosConcluidosCount,
        List<ItemContagemView> porStatus,
        List<ItemContagemView> porPrioridade,
        List<ItemContagemView> porCategoriaProblema,
        List<BlocoDesempenhoView> porBloco,
        List<SerieTemporalChamadosView> serieTemporal) {

    public static final String MSG_UC10_E1_SEM_DADOS = "Sem dados disponíveis para os filtros selecionados";

    public static DashboardMetricasView vazio() {
        return new DashboardMetricasView(
                true,
                MSG_UC10_E1_SEM_DADOS,
                0L,
                0L,
                0L,
                0L,
                0L,
                0L,
                0.0,
                0L,
                0.0,
                0L,
                0.0,
                0L,
                0.0,
                0L,
                0L,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of());
    }
}
