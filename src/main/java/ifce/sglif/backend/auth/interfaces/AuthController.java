package ifce.sglif.backend.auth.interfaces;

import ifce.sglif.backend.auth.application.AlterarSenhaUseCase;
import ifce.sglif.backend.auth.application.AuthResult;
import ifce.sglif.backend.auth.application.LoginUseCase;
import ifce.sglif.backend.auth.application.LogoutUseCase;
import ifce.sglif.backend.auth.application.ObterUsuarioAutenticadoUseCase;
import ifce.sglif.backend.auth.application.RefreshTokenUseCase;
import ifce.sglif.backend.auth.infrastructure.JwtProperties;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {

    private static final String REFRESH_COOKIE_PATH = "/api/v1/auth";

    private final LoginUseCase loginUseCase;
    private final RefreshTokenUseCase refreshTokenUseCase;
    private final LogoutUseCase logoutUseCase;
    private final ObterUsuarioAutenticadoUseCase obterUsuarioAutenticadoUseCase;
    private final AlterarSenhaUseCase alterarSenhaUseCase;
    private final JwtProperties jwtProperties;

    public AuthController(
            LoginUseCase loginUseCase,
            RefreshTokenUseCase refreshTokenUseCase,
            LogoutUseCase logoutUseCase,
            ObterUsuarioAutenticadoUseCase obterUsuarioAutenticadoUseCase,
            AlterarSenhaUseCase alterarSenhaUseCase,
            JwtProperties jwtProperties) {
        this.loginUseCase = loginUseCase;
        this.refreshTokenUseCase = refreshTokenUseCase;
        this.logoutUseCase = logoutUseCase;
        this.obterUsuarioAutenticadoUseCase = obterUsuarioAutenticadoUseCase;
        this.alterarSenhaUseCase = alterarSenhaUseCase;
        this.jwtProperties = jwtProperties;
    }

    @PostMapping("/login")
    public ResponseEntity<AuthTokenResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResult result = loginUseCase.executar(request.login(), request.senha());
        ResponseCookie cookie = buildRefreshCookie(result.refreshTokenOpaco(), result.refreshExpiresIn());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(AuthTokenResponse.from(result));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthTokenResponse> refresh(HttpServletRequest request) {
        String rawRefreshToken = extractRefreshCookie(request);
        AuthResult result = refreshTokenUseCase.executar(rawRefreshToken);
        ResponseCookie cookie = buildRefreshCookie(result.refreshTokenOpaco(), result.refreshExpiresIn());
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookie.toString())
                .body(AuthTokenResponse.from(result));
    }

    @PostMapping("/logout")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        String rawRefreshToken = extractRefreshCookie(request);
        logoutUseCase.executar(rawRefreshToken);
        ResponseCookie clearedCookie = buildRefreshCookie("", 0);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearedCookie.toString())
                .build();
    }

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    public AuthUsuarioResponse me() {
        return AuthUsuarioResponse.from(obterUsuarioAutenticadoUseCase.executar());
    }

    @PostMapping("/alterar-senha")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Void> alterarSenha(@Valid @RequestBody AlterarSenhaRequest request) {
        alterarSenhaUseCase.executar(request.senhaAtual(), request.novaSenha());
        ResponseCookie clearedCookie = buildRefreshCookie("", 0);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, clearedCookie.toString())
                .build();
    }

    private ResponseCookie buildRefreshCookie(String value, long maxAgeSeconds) {
        return ResponseCookie.from(jwtProperties.cookieName(), value)
                .httpOnly(true)
                .secure(jwtProperties.cookieSecure())
                .sameSite("Strict")
                .path(REFRESH_COOKIE_PATH)
                .maxAge(maxAgeSeconds)
                .build();
    }

    private String extractRefreshCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        String cookieName = jwtProperties.cookieName();
        for (Cookie cookie : cookies) {
            if (cookieName.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
