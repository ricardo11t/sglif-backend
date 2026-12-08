package ifce.sglif.backend.usuarios.interfaces;

import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.StatusConta;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;
import java.time.Instant;

public record UsuarioResponse(
        Long id,
        String nomeCompleto,
        String matriculaSiape,
        String emailInstitucional,
        PerfilAcesso perfilAcesso,
        StatusConta statusConta,
        Instant dataCadastro,
        Instant atualizadoEm) {

    public static UsuarioResponse from(UsuarioResumo u) {
        return new UsuarioResponse(
                u.id(),
                u.nomeCompleto(),
                u.matriculaSiape(),
                u.emailInstitucional(),
                u.perfilAcesso(),
                u.statusConta(),
                u.dataCadastro(),
                u.atualizadoEm());
    }
}
