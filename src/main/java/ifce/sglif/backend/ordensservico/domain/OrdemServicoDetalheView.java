package ifce.sglif.backend.ordensservico.domain;

import java.time.Instant;
import java.util.List;

public record OrdemServicoDetalheView(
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
        List<OrdemServicoPausaView> pausas,
        List<BaixaPecaView> baixasPeca) {
}
