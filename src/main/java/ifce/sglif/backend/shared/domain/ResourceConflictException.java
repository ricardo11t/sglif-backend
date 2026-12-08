package ifce.sglif.backend.shared.domain;

public class ResourceConflictException extends DomainException {

    public ResourceConflictException(String code, String message) {
        super(code, message);
    }
}
