package ifce.sglif.backend.usuarios.interfaces;

import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;

public record TecnicoOptionResponse(
        Long id,
        String nomeCompleto,
        String matriculaSiape,
        String emailInstitucional,
        PerfilAcesso perfilAcesso) {

    public static TecnicoOptionResponse from(UsuarioResumo usuario) {
        return new TecnicoOptionResponse(
                usuario.id(),
                usuario.nomeCompleto(),
                usuario.matriculaSiape(),
                usuario.emailInstitucional(),
                usuario.perfilAcesso());
    }
}
