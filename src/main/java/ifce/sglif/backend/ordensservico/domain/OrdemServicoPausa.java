package ifce.sglif.backend.ordensservico.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public class OrdemServicoPausa {

    private final Long id;
    private final Long idOs;
    private final String motivo;
    private final Instant inicioPausa;
    private final Instant fimPausa;

    private OrdemServicoPausa(
            Long id,
            Long idOs,
            String motivo,
            Instant inicioPausa,
            Instant fimPausa) {
        this.id = id;
        this.idOs = Objects.requireNonNull(idOs, "idOs obrigatório");
        this.motivo = validateMotivo(motivo);
        this.inicioPausa = Objects.requireNonNull(inicioPausa, "inicioPausa obrigatório");
        if (fimPausa != null && fimPausa.isBefore(inicioPausa)) {
            throw new BusinessRuleException(
                    "PAUSA_DATA_INVALIDA",
                    "O fim da pausa não pode ser anterior ao seu início.");
        }
        this.fimPausa = fimPausa;
    }

    public static OrdemServicoPausa criar(Long idOs, String motivo, Instant inicioPausa) {
        return new OrdemServicoPausa(null, idOs, motivo, inicioPausa, null);
    }

    public static OrdemServicoPausa reconstituir(
            Long id,
            Long idOs,
            String motivo,
            Instant inicioPausa,
            Instant fimPausa) {
        return new OrdemServicoPausa(id, idOs, motivo, inicioPausa, fimPausa);
    }

    public OrdemServicoPausa fechar(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.fimPausa != null) {
            throw new BusinessRuleException(
                    "PAUSA_JA_ENCERRADA",
                    "Este registro de pausa já foi encerrado.");
        }
        Instant fimEfetivo = agora.isBefore(inicioPausa) ? inicioPausa : agora;
        return new OrdemServicoPausa(this.id, this.idOs, this.motivo, this.inicioPausa, fimEfetivo);
    }

    public long calcularDuracaoSegundos(Instant referenciaAgora) {
        Instant fim = this.fimPausa != null ? this.fimPausa : Objects.requireNonNull(referenciaAgora);
        return Math.max(0L, Duration.between(this.inicioPausa, fim).getSeconds());
    }

    private static String validateMotivo(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new BusinessRuleException(
                    "MOTIVO_PAUSA_OBRIGATORIO",
                    "Informe o motivo da pausa para aguardar peça.");
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 255) {
            throw new BusinessRuleException(
                    "MOTIVO_PAUSA_MUITO_LONGO",
                    "O motivo da pausa deve ter no máximo 255 caracteres.");
        }
        return trimmed;
    }

    public Long getId() {
        return id;
    }

    public Long getIdOs() {
        return idOs;
    }

    public String getMotivo() {
        return motivo;
    }

    public Instant getInicioPausa() {
        return inicioPausa;
    }

    public Instant getFimPausa() {
        return fimPausa;
    }
}
