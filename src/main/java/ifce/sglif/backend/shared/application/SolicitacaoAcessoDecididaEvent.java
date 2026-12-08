package ifce.sglif.backend.shared.application;

public record SolicitacaoAcessoDecididaEvent(
        Long idChamado,
        String protocolo,
        Long idDocenteSolicitante,
        Long idLaboratorio,
        boolean aprovada,
        String motivo) {
}
