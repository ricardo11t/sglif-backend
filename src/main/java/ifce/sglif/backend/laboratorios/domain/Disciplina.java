package ifce.sglif.backend.laboratorios.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.Objects;

/**
 * Domain aggregate representing an academic discipline linked to a laboratory and teacher (RF-03).
 */
public class Disciplina {

    private final Long id;
    private final String codigo;
    private final String nome;
    private final String periodoLetivo;
    private final Long idDocente;
    private final Long idLaboratorio;
    private boolean ativo;
    private final Instant dataCadastro;

    private Disciplina(
            Long id,
            String codigo,
            String nome,
            String periodoLetivo,
            Long idDocente,
            Long idLaboratorio,
            boolean ativo,
            Instant dataCadastro) {
        this.id = id;
        this.codigo = validateText(codigo, "INVALID_DISCIPLINA_CODIGO", "Código da disciplina é obrigatório.", 20);
        this.nome = validateText(nome, "INVALID_DISCIPLINA_NOME", "Nome da disciplina é obrigatório.", 120);
        this.periodoLetivo = validateText(
                periodoLetivo, "INVALID_DISCIPLINA_PERIODO", "Período letivo é obrigatório.", 15);
        this.idDocente = Objects.requireNonNull(idDocente, "idDocente obrigatório");
        this.idLaboratorio = Objects.requireNonNull(idLaboratorio, "idLaboratorio obrigatório");
        this.ativo = ativo;
        this.dataCadastro = Objects.requireNonNull(dataCadastro, "dataCadastro obrigatório");
    }

    public static Disciplina criar(
            String codigo,
            String nome,
            String periodoLetivo,
            Long idDocente,
            Long idLaboratorio,
            Instant agora) {
        return new Disciplina(
                null,
                codigo,
                nome,
                periodoLetivo,
                idDocente,
                idLaboratorio,
                true,
                Objects.requireNonNull(agora, "agora obrigatório"));
    }

    public static Disciplina reconstituir(
            Long id,
            String codigo,
            String nome,
            String periodoLetivo,
            Long idDocente,
            Long idLaboratorio,
            boolean ativo,
            Instant dataCadastro) {
        return new Disciplina(id, codigo, nome, periodoLetivo, idDocente, idLaboratorio, ativo, dataCadastro);
    }

    public void encerrar() {
        if (!this.ativo) {
            throw new BusinessRuleException("DISCIPLINA_ALREADY_CLOSED", "A disciplina já encontra-se encerrada.");
        }
        this.ativo = false;
    }

    private static String validateText(String raw, String code, String emptyMsg, int maxLen) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessRuleException(code, emptyMsg);
        }
        String trimmed = raw.trim().replaceAll("\\s+", " ");
        if (trimmed.length() > maxLen) {
            throw new BusinessRuleException(code, "Valor excede o limite de " + maxLen + " caracteres.");
        }
        return trimmed;
    }

    public Long getId() {
        return id;
    }

    public String getCodigo() {
        return codigo;
    }

    public String getNome() {
        return nome;
    }

    public String getPeriodoLetivo() {
        return periodoLetivo;
    }

    public Long getIdDocente() {
        return idDocente;
    }

    public Long getIdLaboratorio() {
        return idLaboratorio;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Instant getDataCadastro() {
        return dataCadastro;
    }
}
