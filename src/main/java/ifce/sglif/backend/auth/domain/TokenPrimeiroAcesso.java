package ifce.sglif.backend.auth.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.Objects;

public class TokenPrimeiroAcesso {

    public static final int MAX_TENTATIVAS = 5;

    private final Long id;
    private final Long idUsuario;
    private final String codigoHash;
    private int tentativas;
    private final Instant expiraEm;
    private Instant usadoEm;
    private Instant revogadoEm;
    private final Instant criadoEm;

    private TokenPrimeiroAcesso(
            Long id,
            Long idUsuario,
            String codigoHash,
            int tentativas,
            Instant expiraEm,
            Instant usadoEm,
            Instant revogadoEm,
            Instant criadoEm) {
        this.id = id;
        this.idUsuario = Objects.requireNonNull(idUsuario);
        this.codigoHash = Objects.requireNonNull(codigoHash);
        this.tentativas = tentativas;
        this.expiraEm = Objects.requireNonNull(expiraEm);
        this.usadoEm = usadoEm;
        this.revogadoEm = revogadoEm;
        this.criadoEm = Objects.requireNonNull(criadoEm);
    }

    public static TokenPrimeiroAcesso criar(Long idUsuario, String codigoHash, Instant expiraEm, Instant agora) {
        return new TokenPrimeiroAcesso(null, idUsuario, codigoHash, 0, expiraEm, null, null, agora);
    }

    public static TokenPrimeiroAcesso reconstituir(
            Long id,
            Long idUsuario,
            String codigoHash,
            int tentativas,
            Instant expiraEm,
            Instant usadoEm,
            Instant revogadoEm,
            Instant criadoEm) {
        return new TokenPrimeiroAcesso(id, idUsuario, codigoHash, tentativas, expiraEm, usadoEm, revogadoEm, criadoEm);
    }

    public boolean estaAtivoEm(Instant agora) {
        return usadoEm == null
                && revogadoEm == null
                && tentativas < MAX_TENTATIVAS
                && expiraEm.isAfter(agora);
    }

    public boolean validarHash(String hashCandidato, Instant agora) {
        if (!estaAtivoEm(agora)) {
            throw new BusinessRuleException(
                    "FIRST_ACCESS_CODE_EXPIRED",
                    "Código expirado, revogado ou excedeu o limite de tentativas. Solicite um novo código.");
        }
        return codigoHash.equals(hashCandidato);
    }

    public void registrarTentativaInvalida(Instant agora) {
        this.tentativas++;
        if (this.tentativas >= MAX_TENTATIVAS && this.revogadoEm == null) {
            this.revogadoEm = agora;
        }
    }

    public void marcarComoUsado(Instant agora) {
        if (!estaAtivoEm(agora)) {
            throw new BusinessRuleException(
                    "FIRST_ACCESS_CODE_EXPIRED",
                    "Código inválido ou expirado. Solicite um novo código.");
        }
        this.usadoEm = Objects.requireNonNull(agora);
    }

    public void revogar(Instant agora) {
        if (this.usadoEm == null && this.revogadoEm == null) {
            this.revogadoEm = Objects.requireNonNull(agora);
        }
    }

    public Long getId() {
        return id;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }

    public String getCodigoHash() {
        return codigoHash;
    }

    public int getTentativas() {
        return tentativas;
    }

    public Instant getExpiraEm() {
        return expiraEm;
    }

    public Instant getUsadoEm() {
        return usadoEm;
    }

    public Instant getRevogadoEm() {
        return revogadoEm;
    }

    public Instant getCriadoEm() {
        return criadoEm;
    }
}
