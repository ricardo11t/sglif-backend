package ifce.sglif.backend.chamados.domain;

import java.time.Instant;
import java.util.List;

public record ChamadoDetalheView(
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
        Long idLabDestino,
        String labDestinoNome,
        Long idEquipamento,
        String equipamentoPatrimonio,
        String equipamentoTagInterna,
        String equipamentoCategoria,
        String equipamentoModelo,
        Long idSolicitante,
        String solicitanteNome,
        String solicitantePerfil,
        Long idDocentePresente,
        String docentePresenteNome,
        Long idTecnicoAtribuido,
        String tecnicoAtribuidoNome,
        String descricaoJustificativa,
        String motivoCancelamento,
        Long idOrdemServico,
        String statusOrdemServico,
        Instant dataAbertura,
        Instant dataTriagem,
        Instant dataFechamento,
        Instant atualizadoEm,
        List<ChamadoInteracaoView> interacoes) {
}
