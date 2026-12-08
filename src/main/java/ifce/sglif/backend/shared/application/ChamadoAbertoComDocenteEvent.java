package ifce.sglif.backend.shared.application;

public record ChamadoAbertoComDocenteEvent(
        Long idChamado,
        String protocolo,
        Long idDocentePresente,
        Long idSolicitante,
        Long idLaboratorio) {
}
