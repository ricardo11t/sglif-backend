package ifce.sglif.backend.inventario.domain;

import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.Objects;

/**
 * Rich domain aggregate representing an inventory asset and encapsulating state machine DE-02.
 */
public class EquipamentoAtivo {

    public static final String MSG_UC06_E1_DESTINO_INATIVO =
            "Operação cancelada: O laboratório de destino está inativo para manutenção ou reformas";
    public static final String MSG_UC06_E2_EM_MANUTENCAO =
            "Este item não pode ser movido pois encontra-se sob manutenção técnica";

    private final Long id;
    private Long idLaboratorio;
    private String numeroPatrimonio;
    private String tagInterna;
    private String categoria;
    private String fabricanteModelo;
    private StatusOperacionalEquipamento statusOperacional;
    private final Instant dataCadastro;
    private Instant atualizadoEm;
    private Instant excluidoEm;

    private EquipamentoAtivo(
            Long id,
            Long idLaboratorio,
            String numeroPatrimonio,
            String tagInterna,
            String categoria,
            String fabricanteModelo,
            StatusOperacionalEquipamento statusOperacional,
            Instant dataCadastro,
            Instant atualizadoEm,
            Instant excluidoEm) {
        this.id = id;
        this.idLaboratorio = Objects.requireNonNull(idLaboratorio, "idLaboratorio obrigatório");
        this.numeroPatrimonio = validateOptionalText(numeroPatrimonio, "PATRIMONIO_INVALIDO", "Número de patrimônio inválido.", 50);
        this.tagInterna = validateOptionalText(tagInterna, "TAG_INTERNA_INVALIDA", "Tag interna inválida.", 50);
        if (this.numeroPatrimonio == null && this.tagInterna == null) {
            throw new BusinessRuleException(
                    "IDENTIFICACAO_OBRIGATORIA",
                    "O equipamento deve possuir número de patrimônio ou tag interna.");
        }
        this.categoria = validateRequiredText(categoria, "CATEGORIA_INVALIDA", "Categoria do equipamento é obrigatória.", 40);
        this.fabricanteModelo = validateOptionalText(fabricanteModelo, "FABRICANTE_MODELO_INVALIDO", "Fabricante/modelo inválido.", 100);
        this.statusOperacional = Objects.requireNonNull(statusOperacional, "statusOperacional obrigatório");
        this.dataCadastro = Objects.requireNonNull(dataCadastro, "dataCadastro obrigatório");
        this.atualizadoEm = Objects.requireNonNull(atualizadoEm, "atualizadoEm obrigatório");
        this.excluidoEm = excluidoEm;
    }

    public static EquipamentoAtivo criar(
            Long idLaboratorio,
            String numeroPatrimonio,
            String tagInterna,
            String categoria,
            String fabricanteModelo,
            Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        return new EquipamentoAtivo(
                null,
                idLaboratorio,
                numeroPatrimonio,
                tagInterna,
                categoria,
                fabricanteModelo,
                StatusOperacionalEquipamento.OPERACIONAL,
                agora,
                agora,
                null);
    }

    public static EquipamentoAtivo reconstituir(
            Long id,
            Long idLaboratorio,
            String numeroPatrimonio,
            String tagInterna,
            String categoria,
            String fabricanteModelo,
            StatusOperacionalEquipamento statusOperacional,
            Instant dataCadastro,
            Instant atualizadoEm,
            Instant excluidoEm) {
        return new EquipamentoAtivo(
                id,
                idLaboratorio,
                numeroPatrimonio,
                tagInterna,
                categoria,
                fabricanteModelo,
                statusOperacional,
                dataCadastro,
                atualizadoEm,
                excluidoEm);
    }

    public void atualizarDadosCadastrais(
            String novoNumeroPatrimonio,
            String tagInternaFallback,
            String novaCategoria,
            String novoFabricanteModelo,
            Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.statusOperacional == StatusOperacionalEquipamento.INATIVO) {
            throw new BusinessRuleException(
                    "EQUIPAMENTO_INATIVO",
                    "Equipamento baixado (INATIVO) não pode ser alterado.");
        }
        String patrimonioNormalizado = validateOptionalText(
                novoNumeroPatrimonio, "PATRIMONIO_INVALIDO", "Número de patrimônio inválido.", 50);
        String tagEfetiva = this.tagInterna != null
                ? this.tagInterna
                : validateOptionalText(tagInternaFallback, "TAG_INTERNA_INVALIDA", "Tag interna inválida.", 50);
        if (patrimonioNormalizado == null && tagEfetiva == null) {
            throw new BusinessRuleException(
                    "IDENTIFICACAO_OBRIGATORIA",
                    "O equipamento deve manter número de patrimônio ou tag interna.");
        }
        this.numeroPatrimonio = patrimonioNormalizado;
        this.tagInterna = tagEfetiva;
        this.categoria = validateRequiredText(novaCategoria, "CATEGORIA_INVALIDA", "Categoria do equipamento é obrigatória.", 40);
        this.fabricanteModelo = validateOptionalText(novoFabricanteModelo, "FABRICANTE_MODELO_INVALIDO", "Fabricante/modelo inválido.", 100);
        this.atualizadoEm = agora;
    }

    public boolean podeSerAvaliadoEmChecklist() {
        return statusOperacional == StatusOperacionalEquipamento.OPERACIONAL
                || statusOperacional == StatusOperacionalEquipamento.COM_DEFEITO;
    }

    public void marcarOperacional(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (!podeSerAvaliadoEmChecklist()) {
            throw new BusinessRuleException(
                    "EQUIPAMENTO_NAO_AVALIAVEL",
                    "Equipamento em status " + statusOperacional + " não pode ser avaliado pelo checklist.");
        }
        this.statusOperacional = StatusOperacionalEquipamento.OPERACIONAL;
        this.atualizadoEm = agora;
    }

    public void marcarComDefeito(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (!podeSerAvaliadoEmChecklist()) {
            throw new BusinessRuleException(
                    "EQUIPAMENTO_NAO_AVALIAVEL",
                    "Equipamento em status " + statusOperacional + " não pode ser avaliado pelo checklist.");
        }
        this.statusOperacional = StatusOperacionalEquipamento.COM_DEFEITO;
        this.atualizadoEm = agora;
    }

    public void iniciarManutencao(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.statusOperacional == StatusOperacionalEquipamento.INATIVO
                || this.statusOperacional == StatusOperacionalEquipamento.EM_TRANSFERENCIA
                || this.statusOperacional == StatusOperacionalEquipamento.EM_MANUTENCAO) {
            throw new BusinessRuleException(
                    "EQUIPAMENTO_NAO_PODE_ENTRAR_MANUTENCAO",
                    "Equipamento em status " + this.statusOperacional + " não pode iniciar nova manutenção.");
        }
        this.statusOperacional = StatusOperacionalEquipamento.EM_MANUTENCAO;
        this.atualizadoEm = agora;
    }

    public void concluirManutencao(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.statusOperacional != StatusOperacionalEquipamento.EM_MANUTENCAO
                && this.statusOperacional != StatusOperacionalEquipamento.COM_DEFEITO) {
            throw new BusinessRuleException(
                    "EQUIPAMENTO_NAO_EM_MANUTENCAO",
                    "Apenas equipamentos em manutenção ou com defeito retornam a OPERACIONAL ao concluir OS.");
        }
        this.statusOperacional = StatusOperacionalEquipamento.OPERACIONAL;
        this.atualizadoEm = agora;
    }

    public void iniciarTransferencia(
            Long idLaboratorioDestino,
            StatusLaboratorio statusDestino,
            boolean possuiOrdemServicoAberta,
            Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.statusOperacional == StatusOperacionalEquipamento.EM_MANUTENCAO || possuiOrdemServicoAberta) {
            throw new BusinessRuleException("EQUIPAMENTO_EM_MANUTENCAO", MSG_UC06_E2_EM_MANUTENCAO);
        }
        if (statusDestino == StatusLaboratorio.INATIVO) {
            throw new BusinessRuleException("LABORATORIO_DESTINO_INATIVO", MSG_UC06_E1_DESTINO_INATIVO);
        }
        if (statusDestino != StatusLaboratorio.ATIVO) {
            throw new BusinessRuleException(
                    "LABORATORIO_DESTINO_INDISPONIVEL",
                    "O laboratório de destino não está ativo para receber movimentações.");
        }
        if (this.statusOperacional != StatusOperacionalEquipamento.OPERACIONAL) {
            throw new BusinessRuleException(
                    "EQUIPAMENTO_NAO_MOVIMENTAVEL",
                    "Apenas equipamentos com status OPERACIONAL podem iniciar movimentação (status atual: "
                            + this.statusOperacional + ").");
        }
        if (idLaboratorioDestino == null || idLaboratorioDestino.equals(this.idLaboratorio)) {
            throw new BusinessRuleException(
                    "LABORATORIO_DESTINO_IGUAL_ORIGEM",
                    "O laboratório de destino deve ser diferente do laboratório de origem.");
        }
        this.statusOperacional = StatusOperacionalEquipamento.EM_TRANSFERENCIA;
        this.atualizadoEm = agora;
    }

    public void concluirTransferencia(Long idLaboratorioDestino, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        Objects.requireNonNull(idLaboratorioDestino, "idLaboratorioDestino obrigatório");
        if (this.statusOperacional != StatusOperacionalEquipamento.EM_TRANSFERENCIA) {
            throw new BusinessRuleException(
                    "EQUIPAMENTO_NAO_EM_TRANSFERENCIA",
                    "O equipamento não se encontra em transferência ativa.");
        }
        if (idLaboratorioDestino.equals(this.idLaboratorio)) {
            throw new BusinessRuleException(
                    "LABORATORIO_DESTINO_IGUAL_ORIGEM",
                    "O laboratório de destino deve ser diferente do laboratório de origem.");
        }
        this.idLaboratorio = idLaboratorioDestino;
        this.statusOperacional = StatusOperacionalEquipamento.OPERACIONAL;
        this.atualizadoEm = agora;
    }

    public void cancelarTransferencia(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.statusOperacional != StatusOperacionalEquipamento.EM_TRANSFERENCIA) {
            throw new BusinessRuleException(
                    "EQUIPAMENTO_NAO_EM_TRANSFERENCIA",
                    "O equipamento não se encontra em transferência ativa para cancelamento.");
        }
        this.statusOperacional = StatusOperacionalEquipamento.OPERACIONAL;
        this.atualizadoEm = agora;
    }

    public void inativar(boolean possuiOrdemServicoAberta, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.statusOperacional == StatusOperacionalEquipamento.INATIVO) {
            throw new BusinessRuleException("EQUIPAMENTO_JA_INATIVO", "O equipamento já encontra-se inativo.");
        }
        if (this.statusOperacional == StatusOperacionalEquipamento.EM_MANUTENCAO || possuiOrdemServicoAberta) {
            throw new BusinessRuleException(
                    "EQUIPAMENTO_EM_MANUTENCAO",
                    "Equipamento em manutenção técnica não pode ser baixado para INATIVO.");
        }
        if (this.statusOperacional == StatusOperacionalEquipamento.EM_TRANSFERENCIA) {
            throw new BusinessRuleException(
                    "EQUIPAMENTO_EM_TRANSFERENCIA",
                    "Equipamento em transferência não pode ser baixado antes de concluir ou cancelar a movimentação.");
        }
        this.statusOperacional = StatusOperacionalEquipamento.INATIVO;
        this.excluidoEm = agora;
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

    private static String validateOptionalText(String raw, String code, String msg, int maxLen) {
        String normalized = normalizeNullable(raw);
        if (normalized != null && normalized.length() > maxLen) {
            throw new BusinessRuleException(code, msg + " (máximo " + maxLen + " caracteres)");
        }
        return normalized;
    }

    public static String normalizeNullable(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public Long getId() {
        return id;
    }

    public Long getIdLaboratorio() {
        return idLaboratorio;
    }

    public String getNumeroPatrimonio() {
        return numeroPatrimonio;
    }

    public String getTagInterna() {
        return tagInterna;
    }

    public String getCategoria() {
        return categoria;
    }

    public String getFabricanteModelo() {
        return fabricanteModelo;
    }

    public StatusOperacionalEquipamento getStatusOperacional() {
        return statusOperacional;
    }

    public Instant getDataCadastro() {
        return dataCadastro;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public Instant getExcluidoEm() {
        return excluidoEm;
    }
}
