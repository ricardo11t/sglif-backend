package ifce.sglif.backend.shared.application;

import ifce.sglif.backend.shared.domain.UnauthorizedDomainException;
import java.util.Optional;

public interface CurrentActorProvider {

    Optional<AuthenticatedActor> getCurrentActor();

    default AuthenticatedActor requireCurrentActor() {
        return getCurrentActor()
                .orElseThrow(() -> new UnauthorizedDomainException(
                        "AUTHENTICATION_REQUIRED",
                        "Operação exige usuário autenticado."));
    }
}
