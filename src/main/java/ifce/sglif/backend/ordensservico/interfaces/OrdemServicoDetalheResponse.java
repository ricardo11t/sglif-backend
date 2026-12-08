package ifce.sglif.backend.ordensservico.interfaces;

import ifce.sglif.backend.ordensservico.domain.OrdemServicoDetalheView;
import ifce.sglif.backend.ordensservico.domain.StatusReparo;
import java.time.Instant;
import java.util.List;

public record OrdemServicoDetalheResponse(
        Long id,
        Long idChamado,
        String protocoloChamado,
        String categoriaProblema,
        String prioridadeChamado,
        String statusChamado,
        String descricaoChamado,
        Long idLaboratorio,
        String laboratorioNome,
        String laboratorioBloco,
        String laboratorioSala,
        Long idEquipamento,
        String equipamentoPatrimonio,
        String equipamentoTagInterna,
        String equipamentoCategoria,
        String equipamentoModelo,
        String equipamentoStatusOperacional,
        String solicitanteNome,
        String docentePresenteNome,
        Long idTecnico,
        String tecnicoNome,
        String diagnosticoTecnico,
        StatusReparo statusReparo,
        Instant dataInicio,
        Instant pausaIniciadaEm,
        long tempoPausadoSegundos,
        long tempoBrutoSegundos,
        long tempoPausadoTotalSegundos,
        long tempoLiquidoReparoSegundos,
        Instant dataFim,
        Instant atualizadoEm,
        List<OrdemServicoPausaResponse> pausas,
        List<BaixaPecaResponse> baixasPeca) {

    public static OrdemServicoDetalheResponse from(OrdemServicoDetalheView view) {
        List<OrdemServicoPausaResponse> pausas = view.pausas() == null
                ? List.of()
                : view.pausas().stream().map(OrdemServicoPausaResponse::from).toList();
        List<BaixaPecaResponse> baixas = view.baixasPeca() == null
                ? List.of()
                : view.baixasPeca().stream().map(BaixaPecaResponse::from).toList();
        return new OrdemServicoDetalheResponse(
                view.id(),
                view.idChamado(),
                view.protocoloChamado(),
                view.categoriaProblema(),
                view.prioridadeChamado(),
                view.statusChamado(),
                view.descricaoChamado(),
                view.idLaboratorio(),
                view.laboratorioNome(),
                view.laboratorioBloco(),
                view.laboratorioSala(),
                view.idEquipamento(),
                view.equipamentoPatrimonio(),
                view.equipamentoTagInterna(),
                view.equipamentoCategoria(),
                view.equipamentoModelo(),
                view.equipamentoStatusOperacional(),
                view.solicitanteNome(),
                view.docentePresenteNome(),
                view.idTecnico(),
                view.tecnicoNome(),
                view.diagnosticoTecnico(),
                view.statusReparo(),
                view.dataInicio(),
                view.pausaIniciadaEm(),
                view.tempoPausadoSegundos(),
                view.tempoBrutoSegundos(),
                view.tempoPausadoTotalSegundos(),
                view.tempoLiquidoReparoSegundos(),
                view.dataFim(),
                view.atualizadoEm(),
                pausas,
                baixas);
    }
}
