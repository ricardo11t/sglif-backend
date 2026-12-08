package ifce.sglif.backend.auth.infrastructure;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "sglif.jwt")
public record JwtProperties(
        @DefaultValue("sglif-ifce") String issuer,
        String secret,
        @DefaultValue("15m") Duration accessTokenTtl,
        @DefaultValue("7d") Duration refreshTokenTtl,
        @DefaultValue("sglif_refresh_token") String cookieName,
        @DefaultValue("false") boolean cookieSecure) {
}
