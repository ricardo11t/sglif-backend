package ifce.sglif.backend.chamados.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Rich domain aggregate representing a service/tracking ticket and encapsulating state machine DE-01.
 */
public class Chamado {

    public static final String MSG_UC11_E1_DOCENTE_OBRIGATORIO =
            "Por favor, selecione o docente presente durante a aula para prosseguir";

    private final Long id;
    private final String protocolo;
    private CategoriaProblema categoriaProblema;
    private final Long idDocentePresente;
    private final Long idSolicitante;
    private Long idTecnicoAtribuido;
    private final Long idLabOrigem;
    private final Long idLabDestino;
    private final Long idEquipamento;
    private final TipoChamado tipoChamado;
    private PrioridadeChamado prioridade;
    private StatusChamado statusChamado;
    private final String descricaoJustificativa;
    private String motivoCancelamento;
    private final LocalDate periodoAcessoInicio;
    private final LocalDate periodoAcessoFim;
    private final Instant dataAbertura;
    private Instant dataTriagem;
    private Instant dataFechamento;
    private Instant atualizadoEm;

    private Chamado(
            Long id,
            String protocolo,
            CategoriaProblema categoriaProblema,
            Long idDocentePresente,
            Long idSolicitante,
            Long idTecnicoAtribuido,
            Long idLabOrigem,
            Long idLabDestino,
            Long idEquipamento,
            TipoChamado tipoChamado,
            PrioridadeChamado prioridade,
            StatusChamado statusChamado,
            String descricaoJustificativa,
            String motivoCancelamento,
            LocalDate periodoAcessoInicio,
            LocalDate periodoAcessoFim,
            Instant dataAbertura,
            Instant dataTriagem,
            Instant dataFechamento,
            Instant atualizadoEm) {
        this.id = id;
        this.protocolo = validateRequiredText(protocolo, "PROTOCOLO_INVALIDO", "Protocolo do chamado é obrigatório.", 25);
        this.categoriaProblema = Objects.requireNonNull(categoriaProblema, "categoriaProblema obrigatório");
        this.idDocentePresente = idDocentePresente;
        this.idSolicitante = Objects.requireNonNull(idSolicitante, "idSolicitante obrigatório");
        this.idTecnicoAtribuido = idTecnicoAtribuido;
        this.idLabOrigem = Objects.requireNonNull(idLabOrigem, "idLabOrigem obrigatório");
        this.idLabDestino = idLabDestino;
        this.idEquipamento = idEquipamento;
        this.tipoChamado = Objects.requireNonNull(tipoChamado, "tipoChamado obrigatório");
        this.prioridade = Objects.requireNonNull(prioridade, "prioridade obrigatório");
        this.statusChamado = Objects.requireNonNull(statusChamado, "statusChamado obrigatório");
        this.descricaoJustificativa = validateRequiredUnbounded(
                descricaoJustificativa,
                "DESCRICAO_CHAMADO_OBRIGATORIA",
                "Descrição/justificativa do chamado é obrigatória.");
        this.motivoCancelamento = normalizeNullable(motivoCancelamento);
        this.periodoAcessoInicio = periodoAcessoInicio;
        this.periodoAcessoFim = periodoAcessoFim;
        this.dataAbertura = Objects.requireNonNull(dataAbertura, "dataAbertura obrigatório");
        this.dataTriagem = dataTriagem;
        this.dataFechamento = dataFechamento;
        this.atualizadoEm = Objects.requireNonNull(atualizadoEm, "atualizadoEm obrigatório");
    }

    public static Chamado abrirMovimentacao(
            String protocolo,
            Long idSolicitante,
            Long idLabOrigem,
            Long idLabDestino,
            Long idEquipamento,
            String justificativa,
            Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        Objects.requireNonNull(idLabDestino, "idLabDestino obrigatório");
        Objects.requireNonNull(idEquipamento, "idEquipamento obrigatório");
        if (idLabOrigem != null && idLabOrigem.equals(idLabDestino)) {
            throw new BusinessRuleException(
                    "LABORATORIO_DESTINO_IGUAL_ORIGEM",
                    "O laboratório de destino deve ser diferente do laboratório de origem.");
        }
        return new Chamado(
                null,
                protocolo,
                CategoriaProblema.OUTROS,
                null,
                idSolicitante,
                null,
                idLabOrigem,
                idLabDestino,
                idEquipamento,
                TipoChamado.MOVIMENTACAO,
                PrioridadeChamado.MEDIA,
                StatusChamado.ABERTO,
                justificativa,
                null,
                null,
                null,
                agora,
                null,
                null,
                agora);
    }

    public static Chamado abrirManutencaoAutomatica(
            String protocolo,
            Long idSolicitante,
            Long idLabOrigem,
            Long idEquipamento,
            CategoriaProblema categoria,
            String descricao,
            Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        Objects.requireNonNull(idEquipamento, "idEquipamento obrigatório");
        return new Chamado(
                null,
                protocolo,
                categoria != null ? categoria : CategoriaProblema.HARDWARE,
                null,
                idSolicitante,
                null,
                idLabOrigem,
                null,
                idEquipamento,
                TipoChamado.MANUTENCAO,
                PrioridadeChamado.MEDIA,
                StatusChamado.ABERTO,
                descricao,
                null,
                null,
                null,
                agora,
                null,
                null,
                agora);
    }

    public static Chamado abrirManutencaoManual(
            String protocolo,
            Long idSolicitante,
            boolean solicitanteEhAluno,
            Long idDocentePresente,
            Long idLabOrigem,
            Long idEquipamento,
            CategoriaProblema categoriaProblema,
            String descricao,
            Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (solicitanteEhAluno && idDocentePresente == null) {
            throw new BusinessRuleException("DOCENTE_PRESENTE_OBRIGATORIO", MSG_UC11_E1_DOCENTE_OBRIGATORIO);
        }
        return new Chamado(
                null,
                protocolo,
                categoriaProblema != null ? categoriaProblema : CategoriaProblema.HARDWARE,
                idDocentePresente,
                idSolicitante,
                null,
                idLabOrigem,
                null,
                idEquipamento,
                TipoChamado.MANUTENCAO,
                PrioridadeChamado.MEDIA,
                StatusChamado.ABERTO,
                descricao,
                null,
                null,
                null,
                agora,
                null,
                null,
                agora);
    }

    public static String formatUc11E2(String protocolo) {
        String ref = (protocolo == null || protocolo.isBlank()) ? "SEM_PROTOCOLO" : protocolo.trim();
        return "Este equipamento já possui um chamado ativo ou manutenção em andamento (Protocolo #"
                + ref
                + ").";
    }

    public static String formatUc04E1(String protocolo) {
        String ref = (protocolo == null || protocolo.isBlank()) ? "SEM_PROTOCOLO" : protocolo.trim();
        return "Você já possui uma solicitação em andamento para este laboratório (Protocolo #"
                + ref
                + ")";
    }

    public static Chamado abrirSolicitacaoAcesso(
            String protocolo,
            Long idDocenteSolicitante,
            Long idLaboratorio,
            LocalDate periodoInicio,
            LocalDate periodoFim,
            String justificativa,
            Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (periodoInicio == null || periodoFim == null) {
            throw new BusinessRuleException(
                    "PERIODO_ACESSO_OBRIGATORIO",
                    "Informe as datas de início e fim do período de acesso pretendido.");
        }
        if (periodoFim.isBefore(periodoInicio)) {
            throw new BusinessRuleException(
                    "INVALID_ACCESS_PERIOD",
                    "Data final de acesso deve ser igual ou posterior à data inicial.");
        }
        return new Chamado(
                null,
                protocolo,
                CategoriaProblema.OUTROS,
                null,
                idDocenteSolicitante,
                null,
                idLaboratorio,
                null,
                null,
                TipoChamado.SOLICITACAO_ACESSO,
                PrioridadeChamado.MEDIA,
                StatusChamado.ABERTO,
                justificativa,
                null,
                periodoInicio,
                periodoFim,
                agora,
                null,
                null,
                agora);
    }

    public static Chamado reconstituir(
            Long id,
            String protocolo,
            CategoriaProblema categoriaProblema,
            Long idDocentePresente,
            Long idSolicitante,
            Long idTecnicoAtribuido,
            Long idLabOrigem,
            Long idLabDestino,
            Long idEquipamento,
            TipoChamado tipoChamado,
            PrioridadeChamado prioridade,
            StatusChamado statusChamado,
            String descricaoJustificativa,
            String motivoCancelamento,
            LocalDate periodoAcessoInicio,
            LocalDate periodoAcessoFim,
            Instant dataAbertura,
            Instant dataTriagem,
            Instant dataFechamento,
            Instant atualizadoEm) {
        return new Chamado(
                id,
                protocolo,
                categoriaProblema,
                idDocentePresente,
                idSolicitante,
                idTecnicoAtribuido,
                idLabOrigem,
                idLabDestino,
                idEquipamento,
                tipoChamado,
                prioridade,
                statusChamado,
                descricaoJustificativa,
                motivoCancelamento,
                periodoAcessoInicio,
                periodoAcessoFim,
                dataAbertura,
                dataTriagem,
                dataFechamento,
                atualizadoEm);
    }

    public void confirmarRecebimento(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (tipoChamado != TipoChamado.MOVIMENTACAO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Confirmação de recebimento é exclusiva para chamados de movimentação.");
        }
        if (statusChamado != StatusChamado.ABERTO && statusChamado != StatusChamado.EM_ATENDIMENTO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Esta movimentação não está mais pendente de recebimento.");
        }
        this.statusChamado = StatusChamado.CONCLUIDO;
        this.dataFechamento = agora;
        this.atualizadoEm = agora;
    }

    public void cancelar(String motivo, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        String motivoNormalizado = normalizeNullable(motivo);
        if (motivoNormalizado == null) {
            throw new BusinessRuleException(
                    "MOTIVO_CANCELAMENTO_OBRIGATORIO",
                    "O motivo do cancelamento é obrigatório.");
        }
        if (!statusChamado.isAberto()) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Chamados concluídos ou já cancelados não podem ser cancelados.");
        }
        this.statusChamado = StatusChamado.CANCELADO;
        this.motivoCancelamento = motivoNormalizado;
        this.dataFechamento = agora;
        this.atualizadoEm = agora;
    }

    public void triar(
            CategoriaProblema novaCategoria,
            PrioridadeChamado novaPrioridade,
            Long idTecnicoResponsavel,
            Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (tipoChamado != TipoChamado.MANUTENCAO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Apenas chamados de manutenção podem passar pela triagem técnica.");
        }
        if (statusChamado != StatusChamado.ABERTO && statusChamado != StatusChamado.EM_ATENDIMENTO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Apenas chamados em ABERTO ou EM_ATENDIMENTO podem ser triados.");
        }
        if (idTecnicoResponsavel == null) {
            throw new BusinessRuleException(
                    "TECNICO_OBRIGATORIO",
                    "É obrigatório atribuir um técnico responsável na triagem.");
        }
        if (novaCategoria != null) {
            this.categoriaProblema = novaCategoria;
        }
        if (novaPrioridade != null) {
            this.prioridade = novaPrioridade;
        }
        this.idTecnicoAtribuido = idTecnicoResponsavel;
        this.statusChamado = StatusChamado.EM_ATENDIMENTO;
        if (this.dataTriagem == null) {
            this.dataTriagem = agora;
        }
        this.atualizadoEm = agora;
    }

    public void solicitarInformacao(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (statusChamado != StatusChamado.ABERTO && statusChamado != StatusChamado.EM_ATENDIMENTO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Só é possível solicitar informações para chamados em ABERTO ou EM_ATENDIMENTO.");
        }
        this.statusChamado = StatusChamado.AGUARDANDO_INFORMACAO;
        this.atualizadoEm = agora;
    }

    public void responderInformacao(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (statusChamado != StatusChamado.AGUARDANDO_INFORMACAO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "O chamado não está aguardando resposta do solicitante.");
        }
        this.statusChamado = (this.idTecnicoAtribuido != null || this.dataTriagem != null)
                ? StatusChamado.EM_ATENDIMENTO
                : StatusChamado.ABERTO;
        this.atualizadoEm = agora;
    }

    public void concluirPorOrdemServico(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (tipoChamado != TipoChamado.MANUTENCAO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Apenas chamados de manutenção são concluídos por Ordem de Serviço.");
        }
        if (statusChamado != StatusChamado.EM_ATENDIMENTO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "O chamado deve estar EM_ATENDIMENTO para ser concluído pela Ordem de Serviço.");
        }
        this.statusChamado = StatusChamado.CONCLUIDO;
        this.dataFechamento = agora;
        this.atualizadoEm = agora;
    }

    public void aprovarSolicitacaoAcesso(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (tipoChamado != TipoChamado.SOLICITACAO_ACESSO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Aprovação de acesso aplica-se somente a solicitações de acesso.");
        }
        if (statusChamado != StatusChamado.ABERTO && statusChamado != StatusChamado.EM_ATENDIMENTO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Esta solicitação de acesso já foi encerrada anteriormente.");
        }
        this.statusChamado = StatusChamado.CONCLUIDO;
        this.dataFechamento = agora;
        this.atualizadoEm = agora;
    }

    public void indeferirSolicitacaoAcesso(String motivo, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (tipoChamado != TipoChamado.SOLICITACAO_ACESSO) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Indeferimento aplica-se somente a solicitações de acesso.");
        }
        String motivoNormalizado = normalizeNullable(motivo);
        if (motivoNormalizado == null) {
            throw new BusinessRuleException(
                    "MOTIVO_INDEFERIMENTO_OBRIGATORIO",
                    "O motivo do indeferimento é obrigatório.");
        }
        if (!statusChamado.isAberto()) {
            throw new BusinessRuleException(
                    "TRANSICAO_CHAMADO_INVALIDA",
                    "Esta solicitação de acesso já foi encerrada anteriormente.");
        }
        this.statusChamado = StatusChamado.CANCELADO;
        this.motivoCancelamento = motivoNormalizado;
        this.dataFechamento = agora;
        this.atualizadoEm = agora;
    }

    private static String validateRequiredText(String raw, String code, String msg, int maxLen) {
        String normalized = normalizeNullable(raw);
        if (normalized == null) {
            throw new BusinessRuleException(code, msg);
        }
        if (normalized.length() > maxLen) {
            throw new BusinessRuleException(code, msg + " (máximo " + maxLen + " caracteres)");
        }
        return normalized;
    }

    private static String validateRequiredUnbounded(String raw, String code, String msg) {
        String normalized = normalizeNullable(raw);
        if (normalized == null) {
            throw new BusinessRuleException(code, msg);
        }
        return normalized;
    }

    private static String normalizeNullable(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public Long getId() {
        return id;
    }

    public String getProtocolo() {
        return protocolo;
    }

    public CategoriaProblema getCategoriaProblema() {
        return categoriaProblema;
    }

    public Long getIdDocentePresente() {
        return idDocentePresente;
    }

    public Long getIdSolicitante() {
        return idSolicitante;
    }

    public Long getIdTecnicoAtribuido() {
        return idTecnicoAtribuido;
    }

    public Long getIdLabOrigem() {
        return idLabOrigem;
    }

    public Long getIdLabDestino() {
        return idLabDestino;
    }

    public Long getIdEquipamento() {
        return idEquipamento;
    }

    public TipoChamado getTipoChamado() {
        return tipoChamado;
    }

    public PrioridadeChamado getPrioridade() {
        return prioridade;
    }

    public StatusChamado getStatusChamado() {
        return statusChamado;
    }

    public String getDescricaoJustificativa() {
        return descricaoJustificativa;
    }

    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }

    public LocalDate getPeriodoAcessoInicio() {
        return periodoAcessoInicio;
    }

    public LocalDate getPeriodoAcessoFim() {
        return periodoAcessoFim;
    }

    public Instant getDataAbertura() {
        return dataAbertura;
    }

    public Instant getDataTriagem() {
        return dataTriagem;
    }

    public Instant getDataFechamento() {
        return dataFechamento;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
