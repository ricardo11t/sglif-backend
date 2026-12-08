package ifce.sglif.backend.usuarios.interfaces;

import ifce.sglif.backend.usuarios.domain.UsuarioResumo;

public record DocenteOptionResponse(
        Long id,
        String nomeCompleto,
        String matriculaSiape,
        String emailInstitucional) {

    public static DocenteOptionResponse from(UsuarioResumo usuario) {
        return new DocenteOptionResponse(
                usuario.id(),
                usuario.nomeCompleto(),
                usuario.matriculaSiape(),
                usuario.emailInstitucional());
    }
}
