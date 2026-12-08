package ifce.sglif.backend.shared.domain;

import java.util.Objects;

/**
 * Base class for domain and application rule exceptions translated to RFC 9457 ProblemDetail at the API boundary.
 */
public abstract class DomainException extends RuntimeException {

    private final String code;

    protected DomainException(String code, String message) {
        super(Objects.requireNonNull(message, "message must not be null"));
        this.code = Objects.requireNonNull(code, "code must not be null");
    }

    public String getCode() {
        return code;
    }
}
