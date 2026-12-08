package ifce.sglif.backend.shared.application;

import java.time.LocalDate;

public record SolicitacaoAcessoCriadaEvent(
        Long idChamado,
        String protocolo,
        Long idDocenteSolicitante,
        Long idLaboratorio,
        LocalDate dataInicio,
        LocalDate dataFim) {
}
