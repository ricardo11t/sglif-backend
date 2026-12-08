package ifce.sglif.backend.shared.application;

public record UsuarioCadastradoEvent(
        Long idUsuario,
        String nomeCompleto,
        String emailInstitucional,
        String perfilAcesso,
        boolean viaImportacao) {
}
