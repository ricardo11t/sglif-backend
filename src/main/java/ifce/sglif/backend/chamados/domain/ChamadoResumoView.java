package ifce.sglif.backend.chamados.domain;

import java.time.Instant;

public record ChamadoResumoView(
        Long id,
        String protocolo,
        TipoChamado tipoChamado,
        CategoriaProblema categoriaProblema,
        PrioridadeChamado prioridade,
        StatusChamado statusChamado,
        Long idLabOrigem,
        String labOrigemNome,
        String labOrigemBloco,
        String labOrigemSala,
        Long idEquipamento,
        String equipamentoPatrimonio,
        String equipamentoTagInterna,
        String equipamentoCategoria,
        Long idSolicitante,
        String solicitanteNome,
        String solicitantePerfil,
        Long idDocentePresente,
        String docentePresenteNome,
        Long idTecnicoAtribuido,
        String tecnicoAtribuidoNome,
        Long idOrdemServico,
        String statusOrdemServico,
        Instant dataAbertura,
        Instant dataTriagem,
        Instant dataFechamento,
        Instant atualizadoEm) {
}
