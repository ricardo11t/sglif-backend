package ifce.sglif.backend.shared.infrastructure.homolog;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "sglif.homolog")
public record HomologProperties(
        boolean enabled,
        String token,
        String cookieName,
        boolean cookieSecure) {

    public HomologProperties {
        if (cookieName == null || cookieName.isBlank()) {
            cookieName = "sglif_homolog_token";
        }
    }

    public boolean isConfigured() {
        return enabled && token != null && !token.isBlank();
    }
}
