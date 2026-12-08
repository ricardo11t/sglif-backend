package ifce.sglif.backend.shared.infrastructure.homolog;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class HomologCookieFilter extends OncePerRequestFilter {

    private final HomologProperties properties;

    public HomologCookieFilter(HomologProperties properties) {
        this.properties = properties;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {
        try {
            boolean active = properties.isConfigured() && hasValidHomologToken(request);
            HomologContextHolder.setHomolog(active);
            filterChain.doFilter(request, response);
        } finally {
            HomologContextHolder.clear();
        }
    }

    private boolean hasValidHomologToken(HttpServletRequest request) {
        String candidate = extractCookie(request, properties.cookieName());
        if (candidate == null || candidate.isBlank()) {
            candidate = request.getHeader("X-Homolog-Token");
        }
        return isValidToken(candidate, properties.token());
    }

    public static boolean isValidToken(String candidate, String expected) {
        if (candidate == null || candidate.isBlank() || expected == null || expected.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                candidate.trim().getBytes(StandardCharsets.UTF_8),
                expected.trim().getBytes(StandardCharsets.UTF_8));
    }

    private String extractCookie(HttpServletRequest request, String name) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return null;
        }
        for (Cookie cookie : cookies) {
            if (name.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
