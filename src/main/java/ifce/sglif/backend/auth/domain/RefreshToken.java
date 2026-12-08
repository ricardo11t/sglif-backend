package ifce.sglif.backend.auth.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.Objects;

/**
 * Domain entity representing an opaque refresh token stored as a SHA-256 hash.
 */
public class RefreshToken {

    private final Long id;
    private final Long idUsuario;
    private final String tokenHash;
    private final Instant expiraEm;
    private Instant revogadoEm;
    private final Instant criadoEm;
    private final String ipOrigem;

    private RefreshToken(
            Long id,
            Long idUsuario,
            String tokenHash,
            Instant expiraEm,
            Instant revogadoEm,
            Instant criadoEm,
            String ipOrigem) {
        this.id = id;
        this.idUsuario = Objects.requireNonNull(idUsuario, "idUsuario obrigatório");
        if (tokenHash == null || tokenHash.isBlank()) {
            throw new BusinessRuleException("INVALID_REFRESH_TOKEN", "Hash do refresh token é obrigatório.");
        }
        this.tokenHash = tokenHash;
        this.expiraEm = Objects.requireNonNull(expiraEm, "expiraEm obrigatório");
        this.revogadoEm = revogadoEm;
        this.criadoEm = Objects.requireNonNull(criadoEm, "criadoEm obrigatório");
        this.ipOrigem = ipOrigem;
    }

    public static RefreshToken criar(
            Long idUsuario,
            String tokenHash,
            Instant criadoEm,
            Instant expiraEm,
            String ipOrigem) {
        Objects.requireNonNull(criadoEm, "criadoEm obrigatório");
        Objects.requireNonNull(expiraEm, "expiraEm obrigatório");
        if (!expiraEm.isAfter(criadoEm)) {
            throw new BusinessRuleException(
                    "INVALID_REFRESH_EXPIRATION",
                    "Expiração do refresh token deve ser posterior à criação.");
        }
        String sanitizedIp = sanitizeIp(ipOrigem);
        return new RefreshToken(null, idUsuario, tokenHash, expiraEm, null, criadoEm, sanitizedIp);
    }

    public static RefreshToken reconstituir(
            Long id,
            Long idUsuario,
            String tokenHash,
            Instant expiraEm,
            Instant revogadoEm,
            Instant criadoEm,
            String ipOrigem) {
        return new RefreshToken(id, idUsuario, tokenHash, expiraEm, revogadoEm, criadoEm, ipOrigem);
    }

    public boolean estaValido(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        return revogadoEm == null && expiraEm.isAfter(agora);
    }

    public void revogar(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.revogadoEm == null) {
            this.revogadoEm = agora;
        }
    }

    private static String sanitizeIp(String ipOrigem) {
        if (ipOrigem == null || ipOrigem.isBlank()) {
            return null;
        }
        String trimmed = ipOrigem.trim();
        return trimmed.length() > 45 ? trimmed.substring(0, 45) : trimmed;
    }

    public Long getId() {
        return id;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }

    public String getTokenHash() {
        return tokenHash;
    }

    public Instant getExpiraEm() {
        return expiraEm;
    }

    public Instant getRevogadoEm() {
        return revogadoEm;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }

    public String getIpOrigem() {
        return ipOrigem;
    }
}
