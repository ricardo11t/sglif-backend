package ifce.sglif.backend.shared.application;

public record OrdemServicoAguardandoPecaEvent(
        Long idOs,
        Long idChamado,
        String protocolo,
        Long idTecnico,
        String motivo) {
}
