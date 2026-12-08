package ifce.sglif.backend.chamados.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.Objects;

public class ChamadoInteracao {

    private final Long id;
    private final Long idChamado;
    private final Long idAutor;
    private final TipoInteracaoChamado tipoInteracao;
    private final String mensagem;
    private final Instant dataHora;

    private ChamadoInteracao(
            Long id,
            Long idChamado,
            Long idAutor,
            TipoInteracaoChamado tipoInteracao,
            String mensagem,
            Instant dataHora) {
        this.id = id;
        this.idChamado = Objects.requireNonNull(idChamado, "idChamado obrigatório");
        this.idAutor = Objects.requireNonNull(idAutor, "idAutor obrigatório");
        this.tipoInteracao = Objects.requireNonNull(tipoInteracao, "tipoInteracao obrigatório");
        this.mensagem = validateMensagem(mensagem);
        this.dataHora = Objects.requireNonNull(dataHora, "dataHora obrigatório");
    }

    public static ChamadoInteracao criar(
            Long idChamado,
            Long idAutor,
            TipoInteracaoChamado tipoInteracao,
            String mensagem,
            Instant agora) {
        return new ChamadoInteracao(null, idChamado, idAutor, tipoInteracao, mensagem, agora);
    }

    public static ChamadoInteracao reconstituir(
            Long id,
            Long idChamado,
            Long idAutor,
            TipoInteracaoChamado tipoInteracao,
            String mensagem,
            Instant dataHora) {
        return new ChamadoInteracao(id, idChamado, idAutor, tipoInteracao, mensagem, dataHora);
    }

    private static String validateMensagem(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new BusinessRuleException(
                    "MENSAGEM_INTERACAO_OBRIGATORIA",
                    "A mensagem da interação é obrigatória.");
        }
        return raw.trim();
    }

    public Long getId() {
        return id;
    }

    public Long getIdChamado() {
        return idChamado;
    }

    public Long getIdAutor() {
        return idAutor;
    }

    public TipoInteracaoChamado getTipoInteracao() {
        return tipoInteracao;
    }

    public String getMensagem() {
        return mensagem;
    }

    public Instant getDataHora() {
        return dataHora;
    }
}
