package ifce.sglif.backend.auth.interfaces;

import ifce.sglif.backend.auth.application.AuthResult;

public record AuthTokenResponse(
        String accessToken,
        String tokenType,
        long expiresIn,
        AuthUsuarioResponse usuario) {

    public static AuthTokenResponse from(AuthResult result) {
        return new AuthTokenResponse(
                result.accessToken(),
                result.tokenType(),
                result.expiresIn(),
                AuthUsuarioResponse.from(result.usuario()));
    }
}
