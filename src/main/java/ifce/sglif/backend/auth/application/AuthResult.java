package ifce.sglif.backend.auth.application;

import ifce.sglif.backend.usuarios.domain.UsuarioResumo;

public record AuthResult(
        String accessToken,
        String tokenType,
        long expiresIn,
        String refreshTokenOpaco,
        long refreshExpiresIn,
        UsuarioResumo usuario) {
}
