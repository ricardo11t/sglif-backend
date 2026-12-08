package ifce.sglif.backend.auth.infrastructure;

import ifce.sglif.backend.shared.infrastructure.homolog.HomologContextHolder;
import ifce.sglif.backend.shared.interfaces.ProblemDetailsGlobalExceptionHandler;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import tools.jackson.databind.ObjectMapper;

/**
 * Enforces immediate session invalidation (DE-04) by verifying that the authenticated JWT subject
 * remains ATIVO and matches the current {@code usuario.token_version}.
 */
@Component
public class ActiveUserJwtFilter extends OncePerRequestFilter {

    private final JdbcClient jdbcClient;
    private final ObjectMapper objectMapper;

    public ActiveUserJwtFilter(JdbcClient jdbcClient, ObjectMapper objectMapper) {
        this.jdbcClient = jdbcClient;
        this.objectMapper = objectMapper;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated() && authentication.getPrincipal() instanceof Jwt jwt) {
            if (!isTokenSessionActive(jwt)) {
                SecurityContextHolder.clearContext();
                writeSessionRevokedResponse(response);
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private boolean isTokenSessionActive(Jwt jwt) {
        String expectedEnv = HomologContextHolder.isHomolog() ? "homolog" : "default";
        String tokenEnv = jwt.getClaimAsString("env");
        if (tokenEnv != null && !expectedEnv.equals(tokenEnv)) {
            return false;
        }
        Long idUsuario = parseSubject(jwt.getSubject());
        Long tokenVersion = parseTokenVersion(jwt.getClaim("tv"));
        if (idUsuario == null || tokenVersion == null) {
            return false;
        }
        Optional<UserSessionState> state = jdbcClient.sql("""
                SELECT status_conta, token_version
                FROM usuario
                WHERE id_usuario = :id
                """)
                .param("id", idUsuario)
                .query((rs, rowNum) -> new UserSessionState(
                        rs.getString("status_conta"),
                        rs.getLong("token_version")))
                .optional();

        return state.isPresent()
                && "ATIVO".equals(state.get().statusConta())
                && state.get().tokenVersion() == tokenVersion;
    }

    private Long parseSubject(String subject) {
        if (subject == null || subject.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Long parseTokenVersion(Object tvClaim) {
        if (tvClaim instanceof Number number) {
            return number.longValue();
        }
        return null;
    }

    private void writeSessionRevokedResponse(HttpServletResponse response) throws IOException {
        ProblemDetail problem = ProblemDetailsGlobalExceptionHandler.buildProblem(
                HttpStatus.UNAUTHORIZED,
                "Sessão revogada",
                "Sua sessão foi encerrada ou sua conta está inativa. Faça login novamente.",
                "SESSION_REVOKED");
        response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(problem));
    }

    private record UserSessionState(String statusConta, long tokenVersion) {
    }
}
