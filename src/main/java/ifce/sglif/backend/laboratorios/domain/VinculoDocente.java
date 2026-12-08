package ifce.sglif.backend.laboratorios.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

/**
 * Domain aggregate representing an authorization link between a docente and a laboratory (UC03).
 */
public class VinculoDocente {

    private final Long id;
    private final Long idDocente;
    private final Long idLaboratorio;
    private final Long idDisciplina;
    private final TipoVinculo tipoVinculo;
    private boolean ativo;
    private final LocalDate dataInicioAcesso;
    private final LocalDate dataFimAcesso;
    private final Instant dataVinculo;
    private Instant excluidoEm;

    private VinculoDocente(
            Long id,
            Long idDocente,
            Long idLaboratorio,
            Long idDisciplina,
            TipoVinculo tipoVinculo,
            boolean ativo,
            LocalDate dataInicioAcesso,
            LocalDate dataFimAcesso,
            Instant dataVinculo,
            Instant excluidoEm) {
        this.id = id;
        this.idDocente = Objects.requireNonNull(idDocente, "idDocente obrigatório");
        this.idLaboratorio = Objects.requireNonNull(idLaboratorio, "idLaboratorio obrigatório");
        this.tipoVinculo = Objects.requireNonNull(tipoVinculo, "tipoVinculo obrigatório");
        if (tipoVinculo == TipoVinculo.DISCIPLINA && idDisciplina == null) {
            throw new BusinessRuleException(
                    "DISCIPLINA_REQUIRED",
                    "Vínculo do tipo DISCIPLINA exige uma disciplina associada.");
        }
        if (dataInicioAcesso != null && dataFimAcesso != null && dataFimAcesso.isBefore(dataInicioAcesso)) {
            throw new BusinessRuleException(
                    "INVALID_ACCESS_PERIOD",
                    "Data final de acesso deve ser igual ou posterior à data inicial.");
        }
        this.idDisciplina = idDisciplina;
        this.ativo = ativo;
        this.dataInicioAcesso = dataInicioAcesso;
        this.dataFimAcesso = dataFimAcesso;
        this.dataVinculo = Objects.requireNonNull(dataVinculo, "dataVinculo obrigatório");
        this.excluidoEm = excluidoEm;
    }

    public static VinculoDocente criar(
            Long idDocente,
            Long idLaboratorio,
            Long idDisciplina,
            TipoVinculo tipoVinculo,
            LocalDate dataInicioAcesso,
            LocalDate dataFimAcesso,
            Instant agora) {
        return new VinculoDocente(
                null,
                idDocente,
                idLaboratorio,
                idDisciplina,
                tipoVinculo,
                true,
                dataInicioAcesso,
                dataFimAcesso,
                Objects.requireNonNull(agora, "agora obrigatório"),
                null);
    }

    public static VinculoDocente reconstituir(
            Long id,
            Long idDocente,
            Long idLaboratorio,
            Long idDisciplina,
            TipoVinculo tipoVinculo,
            boolean ativo,
            LocalDate dataInicioAcesso,
            LocalDate dataFimAcesso,
            Instant dataVinculo,
            Instant excluidoEm) {
        return new VinculoDocente(
                id,
                idDocente,
                idLaboratorio,
                idDisciplina,
                tipoVinculo,
                ativo,
                dataInicioAcesso,
                dataFimAcesso,
                dataVinculo,
                excluidoEm);
    }

    public void revogar(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (!this.ativo) {
            throw new BusinessRuleException("VINCULO_ALREADY_REVOKED", "Este vínculo já foi revogado.");
        }
        this.ativo = false;
        this.excluidoEm = agora;
    }

    public boolean estaVigenteEm(LocalDate data) {
        Objects.requireNonNull(data, "data obrigatória");
        if (!this.ativo) {
            return false;
        }
        boolean aposInicio = this.dataInicioAcesso == null || !data.isBefore(this.dataInicioAcesso);
        boolean antesFim = this.dataFimAcesso == null || !data.isAfter(this.dataFimAcesso);
        return aposInicio && antesFim;
    }

    public boolean estaExpiradoEm(LocalDate data) {
        Objects.requireNonNull(data, "data obrigatória");
        return this.dataFimAcesso != null && data.isAfter(this.dataFimAcesso);
    }

    public Long getId() {
        return id;
    }

    public Long getIdDocente() {
        return idDocente;
    }

    public Long getIdLaboratorio() {
        return idLaboratorio;
    }

    public Long getIdDisciplina() {
        return idDisciplina;
    }

    public TipoVinculo getTipoVinculo() {
        return tipoVinculo;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public LocalDate getDataInicioAcesso() {
        return dataInicioAcesso;
    }

    public LocalDate getDataFimAcesso() {
        return dataFimAcesso;
    }

    public Instant getDataVinculo() {
        return dataVinculo;
    }

    public Instant getExcluidoEm() {
        return excluidoEm;
    }
}
