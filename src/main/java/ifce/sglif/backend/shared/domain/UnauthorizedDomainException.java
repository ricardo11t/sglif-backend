package ifce.sglif.backend.shared.domain;

public class UnauthorizedDomainException extends DomainException {

    public UnauthorizedDomainException(String code, String message) {
        super(code, message);
    }
}
