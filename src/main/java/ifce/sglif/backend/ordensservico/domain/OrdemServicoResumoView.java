package ifce.sglif.backend.ordensservico.domain;

import java.time.Instant;

public record OrdemServicoResumoView(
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
}
