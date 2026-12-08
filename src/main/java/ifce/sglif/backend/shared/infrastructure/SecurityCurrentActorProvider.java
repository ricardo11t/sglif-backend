package ifce.sglif.backend.shared.infrastructure;

import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import java.util.Optional;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class SecurityCurrentActorProvider implements CurrentActorProvider {

    @Override
    public Optional<AuthenticatedActor> getCurrentActor() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null
                || !authentication.isAuthenticated()
                || authentication instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }

        Object details = authentication.getDetails();
        if (details instanceof AuthenticatedActor actor) {
            return Optional.of(actor);
        }

        Object principal = authentication.getPrincipal();
        if (principal instanceof AuthenticatedActor actor) {
            return Optional.of(actor);
        }

        if (principal instanceof Jwt jwt) {
            Long idUsuario = parseSubjectAsLong(jwt.getSubject());
            if (idUsuario == null) {
                return Optional.empty();
            }
            return Optional.of(new AuthenticatedActor(
                    idUsuario,
                    jwt.getClaimAsString("role"),
                    jwt.getClaimAsString("email"),
                    jwt.getClaimAsString("nome")));
        }

        return Optional.empty();
    }

    private Long parseSubjectAsLong(String subject) {
        if (subject == null || subject.isBlank()) {
            return null;
        }
        try {
            return Long.parseLong(subject);
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
