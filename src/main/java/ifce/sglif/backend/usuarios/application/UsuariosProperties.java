package ifce.sglif.backend.usuarios.application;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

@ConfigurationProperties(prefix = "sglif.usuarios")
public record UsuariosProperties(
        @DefaultValue({"ifce.edu.br", "aluno.ifce.edu.br"}) List<String> allowedEmailDomains) {
}
