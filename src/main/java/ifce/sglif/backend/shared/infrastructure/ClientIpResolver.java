package ifce.sglif.backend.shared.infrastructure;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

/**
 * Resolves the originating client IP address from the active HTTP request.
 * Relies on {@code server.forward-headers-strategy=framework} to safely unwrap proxy headers.
 */
@Component
public class ClientIpResolver {

    public String resolveCurrentIp() {
        RequestAttributes attributes = RequestContextHolder.getRequestAttributes();
        if (!(attributes instanceof ServletRequestAttributes servletAttributes)) {
            return "127.0.0.1";
        }
        return resolveFromRequest(servletAttributes.getRequest());
    }

    public String resolveFromRequest(HttpServletRequest request) {
        if (request == null) {
            return "127.0.0.1";
        }
        String ip = request.getRemoteAddr();
        if (ip == null || ip.isBlank()) {
            return "127.0.0.1";
        }
        return ip.length() > 45 ? ip.substring(0, 45) : ip;
    }
}
