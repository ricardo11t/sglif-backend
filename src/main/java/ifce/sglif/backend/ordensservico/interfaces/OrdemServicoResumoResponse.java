package ifce.sglif.backend.ordensservico.interfaces;

import ifce.sglif.backend.ordensservico.domain.OrdemServicoResumoView;
import ifce.sglif.backend.ordensservico.domain.StatusReparo;
import java.time.Instant;

public record OrdemServicoResumoResponse(
        Long id,
        Long idChamado,
        String protocoloChamado,
        String categoriaProblema,
        String prioridadeChamado,
        String statusChamado,
        Long idLaboratorio,
        String laboratorioNome,
        String laboratorioBloco,
        String laboratorioSala,
        Long idEquipamento,
        String equipamentoPatrimonio,
        String equipamentoTagInterna,
        String equipamentoCategoria,
        Long idTecnico,
        String tecnicoNome,
        StatusReparo statusReparo,
        Instant dataInicio,
        Instant pausaIniciadaEm,
        long tempoPausadoSegundos,
        long tempoBrutoSegundos,
        long tempoPausadoTotalSegundos,
        long tempoLiquidoReparoSegundos,
        Instant dataFim,
        Instant atualizadoEm) {

    public static OrdemServicoResumoResponse from(OrdemServicoResumoView view) {
        return new OrdemServicoResumoResponse(
                view.id(),
                view.idChamado(),
                view.protocoloChamado(),
                view.categoriaProblema(),
                view.prioridadeChamado(),
                view.statusChamado(),
                view.idLaboratorio(),
                view.laboratorioNome(),
                view.laboratorioBloco(),
                view.laboratorioSala(),
                view.idEquipamento(),
                view.equipamentoPatrimonio(),
                view.equipamentoTagInterna(),
                view.equipamentoCategoria(),
                view.idTecnico(),
                view.tecnicoNome(),
                view.statusReparo(),
                view.dataInicio(),
                view.pausaIniciadaEm(),
                view.tempoPausadoSegundos(),
                view.tempoBrutoSegundos(),
                view.tempoPausadoTotalSegundos(),
                view.tempoLiquidoReparoSegundos(),
                view.dataFim(),
                view.atualizadoEm());
    }
}
