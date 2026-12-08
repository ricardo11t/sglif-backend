package ifce.sglif.backend.chamados.domain;

import java.time.Instant;
import java.time.LocalDate;

public record SolicitacaoAcessoView(
        Long id,
        String protocolo,
        StatusChamado statusChamado,
        Long idSolicitante,
        String solicitanteNome,
        String solicitanteMatricula,
        String solicitanteEmail,
        Long idLaboratorio,
        String laboratorioNome,
        String laboratorioBloco,
        String laboratorioSala,
        LocalDate periodoAcessoInicio,
        LocalDate periodoAcessoFim,
        String justificativa,
        String motivoDecisao,
        Instant dataAbertura,
        Instant dataFechamento,
        Instant atualizadoEm) {
}
