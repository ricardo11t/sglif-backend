package ifce.sglif.backend.auth.infrastructure;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "sglif.bootstrap.admin")
public record BootstrapAdminProperties(
        @DefaultValue("true") boolean enabled,
        @DefaultValue("Administrador SGLIF") String nome,
        @DefaultValue("SIAPE-ADMIN-01") String matricula,
        @DefaultValue("admin@ifce.edu.br") String email,
        String password) {
}
