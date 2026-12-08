package ifce.sglif.backend.shared.application;

public record DocenteVinculadoEvent(
        Long idVinculo,
        Long idDocente,
        Long idLaboratorio,
        String nomeLaboratorio,
        String tipoVinculo) {
}
