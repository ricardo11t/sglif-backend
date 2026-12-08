package ifce.sglif.backend.chamados.domain;

public enum StatusChamado {
    ABERTO,
    EM_ATENDIMENTO,
    AGUARDANDO_INFORMACAO,
    CONCLUIDO,
    CANCELADO;

    public boolean isAberto() {
        return this == ABERTO || this == EM_ATENDIMENTO || this == AGUARDANDO_INFORMACAO;
    }
}
