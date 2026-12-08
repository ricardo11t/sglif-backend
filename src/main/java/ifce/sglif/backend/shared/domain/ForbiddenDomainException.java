package ifce.sglif.backend.shared.domain;

public class ForbiddenDomainException extends DomainException {

    public ForbiddenDomainException(String code, String message) {
        super(code, message);
    }
}
