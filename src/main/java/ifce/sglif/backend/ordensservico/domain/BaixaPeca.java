package ifce.sglif.backend.ordensservico.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.Objects;

public class BaixaPeca {

    private final Long id;
    private final Long idOs;
    private final Long idPeca;
    private final String descricaoPeca;
    private final int quantidade;
    private final Instant dataBaixa;

    private BaixaPeca(
            Long id,
            Long idOs,
            Long idPeca,
            String descricaoPeca,
            int quantidade,
            Instant dataBaixa) {
        this.id = id;
        this.idOs = Objects.requireNonNull(idOs, "idOs obrigatório");
        this.idPeca = idPeca;
        this.descricaoPeca = validateDescricao(descricaoPeca);
        if (quantidade < 1) {
            throw new BusinessRuleException("QUANTIDADE_BAIXA_INVALIDA", "A quantidade da baixa deve ser no mínimo 1.");
        }
        this.quantidade = quantidade;
        this.dataBaixa = Objects.requireNonNull(dataBaixa, "dataBaixa obrigatório");
    }

    public static BaixaPeca registrar(
            Long idOs,
            Long idPeca,
            String descricaoPeca,
            int quantidade,
            Instant agora) {
        return new BaixaPeca(null, idOs, idPeca, descricaoPeca, quantidade, agora);
    }

    public static BaixaPeca reconstituir(
            Long id,
            Long idOs,
            Long idPeca,
            String descricaoPeca,
            int quantidade,
            Instant dataBaixa) {
        return new BaixaPeca(id, idOs, idPeca, descricaoPeca, quantidade, dataBaixa);
    }

    private static String validateDescricao(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new BusinessRuleException("DESCRICAO_PECA_OBRIGATORIA", "Descrição da peça utilizada é obrigatória.");
        }
        String trimmed = raw.trim();
        if (trimmed.length() > 100) {
            throw new BusinessRuleException(
                    "DESCRICAO_PECA_MUITO_LONGA",
                    "A descrição da peça deve ter no máximo 100 caracteres.");
        }
        return trimmed;
    }

    public Long getId() {
        return id;
    }

    public Long getIdOs() {
        return idOs;
    }

    public Long getIdPeca() {
        return idPeca;
    }

    public String getDescricaoPeca() {
        return descricaoPeca;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public Instant getDataBaixa() {
        return dataBaixa;
    }
}
