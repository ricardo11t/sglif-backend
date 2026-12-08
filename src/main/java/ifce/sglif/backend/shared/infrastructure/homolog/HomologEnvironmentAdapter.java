package ifce.sglif.backend.shared.infrastructure.homolog;

import ifce.sglif.backend.shared.application.HomologEnvironmentPort;
import org.springframework.stereotype.Component;

@Component
public class HomologEnvironmentAdapter implements HomologEnvironmentPort {

    @Override
    public boolean isHomologActive() {
        return HomologContextHolder.isHomolog();
    }
}
