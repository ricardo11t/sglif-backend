package ifce.sglif.backend.usuarios.domain;

import java.time.Instant;

public record UsuarioResumo(
        Long id,
        String nomeCompleto,
        String matriculaSiape,
        String emailInstitucional,
        PerfilAcesso perfilAcesso,
        StatusConta statusConta,
        Instant dataCadastro,
        Instant atualizadoEm) {

    public static UsuarioResumo from(Usuario u) {
        return new UsuarioResumo(
                u.getId(),
                u.getNomeCompleto().valor(),
                u.getMatriculaSiape().valor(),
                u.getEmailInstitucional().valor(),
                u.getPerfilAcesso(),
                u.getStatusConta(),
                u.getDataCadastro(),
                u.getAtualizadoEm());
    }
}
