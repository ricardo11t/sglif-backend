package ifce.sglif.backend.shared.application;

public record AuthenticatedActor(
        Long idUsuario,
        String perfilAcesso,
        String emailInstitucional,
        String nomeCompleto) {
}
