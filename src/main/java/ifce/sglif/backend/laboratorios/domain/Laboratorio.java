package ifce.sglif.backend.laboratorios.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Rich domain aggregate representing a physical laboratory and encapsulating state machine DE-05.
 */
public class Laboratorio {

    private final Long id;
    private String nomeIdentificacao;
    private String bloco;
    private String sala;
    private String curso;
    private Integer capacidadeAlunos;
    private StatusLaboratorio statusLaboratorio;
    private LocalDate previsaoRetorno;
    private final Instant dataCadastro;
    private Instant atualizadoEm;
    private Instant excluidoEm;

    private Laboratorio(
            Long id,
            String nomeIdentificacao,
            String bloco,
            String sala,
            String curso,
            Integer capacidadeAlunos,
            StatusLaboratorio statusLaboratorio,
            LocalDate previsaoRetorno,
            Instant dataCadastro,
            Instant atualizadoEm,
            Instant excluidoEm) {
        this.id = id;
        this.nomeIdentificacao = validateNome(nomeIdentificacao);
        this.bloco = validateRequiredText(bloco, "INVALID_LAB_BLOCO", "Bloco é obrigatório.", 20);
        this.sala = validateRequiredText(sala, "INVALID_LAB_SALA", "Sala é obrigatória.", 20);
        this.curso = validateOptionalCurso(curso);
        this.capacidadeAlunos = validateCapacidade(capacidadeAlunos);
        this.statusLaboratorio = Objects.requireNonNull(statusLaboratorio, "statusLaboratorio obrigatório");
        this.previsaoRetorno = previsaoRetorno;
        this.dataCadastro = Objects.requireNonNull(dataCadastro, "dataCadastro obrigatório");
        this.atualizadoEm = Objects.requireNonNull(atualizadoEm, "atualizadoEm obrigatório");
        this.excluidoEm = excluidoEm;
    }

    public static Laboratorio criar(
            String nomeIdentificacao,
            String bloco,
            String sala,
            String curso,
            Integer capacidadeAlunos,
            StatusLaboratorio statusInicial,
            LocalDate previsaoRetorno,
            Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        StatusLaboratorio status = statusInicial == null ? StatusLaboratorio.ATIVO : statusInicial;
        Instant excluido = status == StatusLaboratorio.INATIVO ? agora : null;
        LocalDate retorno = status == StatusLaboratorio.INATIVO ? previsaoRetorno : null;
        return new Laboratorio(
                null,
                nomeIdentificacao,
                bloco,
                sala,
                curso,
                capacidadeAlunos,
                status,
                retorno,
                agora,
                agora,
                excluido);
    }

    public static Laboratorio reconstituir(
            Long id,
            String nomeIdentificacao,
            String bloco,
            String sala,
            String curso,
            Integer capacidadeAlunos,
            StatusLaboratorio statusLaboratorio,
            LocalDate previsaoRetorno,
            Instant dataCadastro,
            Instant atualizadoEm,
            Instant excluidoEm) {
        return new Laboratorio(
                id,
                nomeIdentificacao,
                bloco,
                sala,
                curso,
                capacidadeAlunos,
                statusLaboratorio,
                previsaoRetorno,
                dataCadastro,
                atualizadoEm,
                excluidoEm);
    }

    public void atualizar(
            String nomeIdentificacao,
            String bloco,
            String sala,
            String curso,
            Integer capacidadeAlunos,
            Instant agora) {
        this.nomeIdentificacao = validateNome(nomeIdentificacao);
        this.bloco = validateRequiredText(bloco, "INVALID_LAB_BLOCO", "Bloco é obrigatório.", 20);
        this.sala = validateRequiredText(sala, "INVALID_LAB_SALA", "Sala é obrigatória.", 20);
        this.curso = validateOptionalCurso(curso);
        this.capacidadeAlunos = validateCapacidade(capacidadeAlunos);
        this.atualizadoEm = Objects.requireNonNull(agora, "agora obrigatório");
    }

    public void ativar(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        this.statusLaboratorio = StatusLaboratorio.ATIVO;
        this.excluidoEm = null;
        this.previsaoRetorno = null;
        this.atualizadoEm = agora;
    }

    public void inativar(LocalDate previsaoRetorno, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        this.statusLaboratorio = StatusLaboratorio.INATIVO;
        this.previsaoRetorno = previsaoRetorno;
        this.excluidoEm = agora;
        this.atualizadoEm = agora;
    }

    public boolean estaAtivo() {
        return this.statusLaboratorio == StatusLaboratorio.ATIVO;
    }

    private static String validateNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new BusinessRuleException("INVALID_LAB_NAME", "Nome de identificação do laboratório é obrigatório.");
        }
        String normalized = nome.trim().replaceAll("\\s+", " ");
        if (normalized.length() < 2 || normalized.length() > 80) {
            throw new BusinessRuleException(
                    "INVALID_LAB_NAME",
                    "Nome de identificação do laboratório deve ter entre 2 e 80 caracteres.");
        }
        return normalized;
    }

    private static String validateRequiredText(String value, String code, String requiredMsg, int maxLen) {
        if (value == null || value.isBlank()) {
            throw new BusinessRuleException(code, requiredMsg);
        }
        String trimmed = value.trim().replaceAll("\\s+", " ");
        if (trimmed.length() > maxLen) {
            throw new BusinessRuleException(code, "Campo excede o limite de " + maxLen + " caracteres.");
        }
        return trimmed;
    }

    private static String validateOptionalCurso(String curso) {
        if (curso == null || curso.isBlank()) {
            return null;
        }
        String trimmed = curso.trim().replaceAll("\\s+", " ");
        if (trimmed.length() > 80) {
            throw new BusinessRuleException("INVALID_LAB_CURSO", "Curso deve ter no máximo 80 caracteres.");
        }
        return trimmed;
    }

    private static Integer validateCapacidade(Integer capacidade) {
        if (capacidade != null && capacidade < 0) {
            throw new BusinessRuleException("INVALID_LAB_CAPACIDADE", "Capacidade de alunos não pode ser negativa.");
        }
        return capacidade;
    }

    public Long getId() {
        return id;
    }

    public String getNomeIdentificacao() {
        return nomeIdentificacao;
    }

    public String getBloco() {
        return bloco;
    }

    public String getSala() {
        return sala;
    }

    public String getCurso() {
        return curso;
    }

    public Integer getCapacidadeAlunos() {
        return capacidadeAlunos;
    }

    public StatusLaboratorio getStatusLaboratorio() {
        return statusLaboratorio;
    }

    public LocalDate getPrevisaoRetorno() {
        return previsaoRetorno;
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
