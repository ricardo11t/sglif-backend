package ifce.sglif.backend.chamados.interfaces;

import ifce.sglif.backend.chamados.domain.SolicitacaoAcessoView;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import java.time.Instant;
import java.time.LocalDate;

public record SolicitacaoAcessoResponse(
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

    public static SolicitacaoAcessoResponse from(SolicitacaoAcessoView view) {
        return new SolicitacaoAcessoResponse(
                view.id(),
                view.protocolo(),
                view.statusChamado(),
                view.idSolicitante(),
                view.solicitanteNome(),
                view.solicitanteMatricula(),
                view.solicitanteEmail(),
                view.idLaboratorio(),
                view.laboratorioNome(),
                view.laboratorioBloco(),
                view.laboratorioSala(),
                view.periodoAcessoInicio(),
                view.periodoAcessoFim(),
                view.justificativa(),
                view.motivoDecisao(),
                view.dataAbertura(),
                view.dataFechamento(),
                view.atualizadoEm());
    }
}
