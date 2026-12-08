package ifce.sglif.backend.dashboard.interfaces;

import ifce.sglif.backend.dashboard.domain.BlocoDesempenhoView;
import ifce.sglif.backend.dashboard.domain.DashboardMetricasView;
import ifce.sglif.backend.dashboard.domain.ItemContagemView;
import ifce.sglif.backend.dashboard.domain.SerieTemporalChamadosView;
import java.time.LocalDate;
import java.util.List;

public record DashboardMetricasResponse(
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
        List<ItemContagemItem> porStatus,
        List<ItemContagemItem> porPrioridade,
        List<ItemContagemItem> porCategoriaProblema,
        List<BlocoDesempenhoItem> porBloco,
        List<SerieTemporalItem> serieTemporal) {

    public static DashboardMetricasResponse from(DashboardMetricasView view) {
        return new DashboardMetricasResponse(
                view.semDados(),
                view.mensagemEstadoVazio(),
                view.totalChamados(),
                view.chamadosAbertos(),
                view.chamadosEmAtendimento(),
                view.chamadosAguardandoInformacao(),
                view.chamadosConcluidos(),
                view.chamadosCancelados(),
                view.tmaMedioHoras(),
                view.tmaMedioSegundos(),
                view.tempoTriagemMedioMinutos(),
                view.tempoTriagemMedioSegundos(),
                view.mttrMedioHoras(),
                view.mttrMedioSegundos(),
                view.tempoPausadoMedioHoras(),
                view.osFinalizadasCount(),
                view.chamadosConcluidosCount(),
                view.porStatus().stream().map(ItemContagemItem::from).toList(),
                view.porPrioridade().stream().map(ItemContagemItem::from).toList(),
                view.porCategoriaProblema().stream().map(ItemContagemItem::from).toList(),
                view.porBloco().stream().map(BlocoDesempenhoItem::from).toList(),
                view.serieTemporal().stream().map(SerieTemporalItem::from).toList());
    }

    public record ItemContagemItem(String chave, long quantidade) {
        static ItemContagemItem from(ItemContagemView view) {
            return new ItemContagemItem(view.chave(), view.quantidade());
        }
    }

    public record BlocoDesempenhoItem(
            String bloco,
            long totalChamados,
            long abertos,
            long concluidos,
            double tmaMedioHoras,
            double mttrMedioHoras) {
        static BlocoDesempenhoItem from(BlocoDesempenhoView view) {
            return new BlocoDesempenhoItem(
                    view.bloco(),
                    view.totalChamados(),
                    view.abertos(),
                    view.concluidos(),
                    view.tmaMedioHoras(),
                    view.mttrMedioHoras());
        }
    }

    public record SerieTemporalItem(LocalDate data, long abertos, long concluidos) {
        static SerieTemporalItem from(SerieTemporalChamadosView view) {
            return new SerieTemporalItem(view.data(), view.abertos(), view.concluidos());
        }
    }
}
