package ifce.sglif.backend.shared.interfaces;

import ifce.sglif.backend.shared.infrastructure.homolog.HomologContextHolder;
import ifce.sglif.backend.shared.infrastructure.homolog.HomologCookieFilter;
import ifce.sglif.backend.shared.infrastructure.homolog.HomologProperties;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.time.Duration;
import java.util.List;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/v1/homolog")
public class HomologController {

    private static final List<CredencialDemo> CREDENCIAIS_DEMO = List.of(
            new CredencialDemo("ADMINISTRADOR", "admin.homolog@ifce.edu.br", "SIAPE-HMG-01", "Homolog@2026"),
            new CredencialDemo("DOCENTE", "carlos.lima@ifce.edu.br", "SIAPE-HMG-101", "Homolog@2026"),
            new CredencialDemo("TECNICO", "lucas.andrade@ifce.edu.br", "SIAPE-HMG-201", "Homolog@2026"),
            new CredencialDemo("ALUNO", "joao.alencar@aluno.ifce.edu.br", "2026101001", "Homolog@2026"),
            new CredencialDemo("PRIMEIRO_ACESSO (INATIVO)", "primeiro.acesso@ifce.edu.br", "2026999", "Ativar via /primeiro-acesso"));

    private final HomologProperties properties;

    public HomologController(HomologProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/status")
    public ResponseEntity<HomologStatusResponse> status() {
        boolean habilitado = properties.isConfigured();
        boolean ativo = habilitado && HomologContextHolder.isHomolog();
        return ResponseEntity.ok(new HomologStatusResponse(
                habilitado,
                ativo,
                ativo ? CREDENCIAIS_DEMO : List.of()));
    }

    @PostMapping("/validar")
    public ResponseEntity<HomologStatusResponse> validar(
            @Valid @RequestBody ValidarTokenRequest request,
            HttpServletResponse response) {
        if (!properties.isConfigured()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Ambiente de homologação não está habilitado.");
        }
        if (!HomologCookieFilter.isValidToken(request.token(), properties.token())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token de homologação inválido.");
        }

        ResponseCookie cookie = ResponseCookie.from(properties.cookieName(), properties.token().trim())
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ofHours(12))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());

        return ResponseEntity.ok(new HomologStatusResponse(true, true, CREDENCIAIS_DEMO));
    }

    @PostMapping("/sair")
    public ResponseEntity<HomologStatusResponse> sair(HttpServletResponse response) {
        ResponseCookie expired = ResponseCookie.from(properties.cookieName(), "")
                .httpOnly(true)
                .secure(properties.cookieSecure())
                .sameSite("Lax")
                .path("/")
                .maxAge(Duration.ZERO)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, expired.toString());

        return ResponseEntity.ok(new HomologStatusResponse(properties.isConfigured(), false, List.of()));
    }

    public record ValidarTokenRequest(@NotBlank(message = "Informe o token de homologação.") String token) {
    }

    public record CredencialDemo(String perfil, String email, String matricula, String senha) {
    }

    public record HomologStatusResponse(
            boolean habilitado,
            boolean ativo,
            List<CredencialDemo> credenciaisDemo) {
    }
}
