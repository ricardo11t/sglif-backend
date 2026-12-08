package ifce.sglif.backend.auth.interfaces;

import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.StatusConta;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;

public record AuthUsuarioResponse(
        Long id,
        String nomeCompleto,
        String matriculaSiape,
        String emailInstitucional,
        PerfilAcesso perfilAcesso,
        StatusConta statusConta) {

    public static AuthUsuarioResponse from(UsuarioResumo usuario) {
        return new AuthUsuarioResponse(
                usuario.id(),
                usuario.nomeCompleto(),
                usuario.matriculaSiape(),
                usuario.emailInstitucional(),
                usuario.perfilAcesso(),
                usuario.statusConta());
    }
}
