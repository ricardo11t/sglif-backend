package ifce.sglif.backend.laboratorios.infrastructure;

import ifce.sglif.backend.laboratorios.domain.TipoVinculo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(name = "docente_laboratorio")
public class DocenteLaboratorioJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_vinculo")
    private Long id;

    @Column(name = "id_docente", nullable = false)
    private Long idDocente;

    @Column(name = "id_laboratorio", nullable = false)
    private Long idLaboratorio;

    @Column(name = "id_disciplina")
    private Long idDisciplina;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_vinculo", nullable = false, length = 30)
    private TipoVinculo tipoVinculo;

    @Column(name = "ativo", nullable = false)
    private boolean ativo;

    @Column(name = "data_inicio_acesso")
    private LocalDate dataInicioAcesso;

    @Column(name = "data_fim_acesso")
    private LocalDate dataFimAcesso;

    @Column(name = "data_vinculo", nullable = false)
    private Instant dataVinculo;

    @Column(name = "excluido_em")
    private Instant excluidoEm;

    protected DocenteLaboratorioJpaEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getIdDocente() {
        return idDocente;
    }

    public void setIdDocente(Long idDocente) {
        this.idDocente = idDocente;
    }

    public Long getIdLaboratorio() {
        return idLaboratorio;
    }

    public void setIdLaboratorio(Long idLaboratorio) {
        this.idLaboratorio = idLaboratorio;
    }

    public Long getIdDisciplina() {
        return idDisciplina;
    }

    public void setIdDisciplina(Long idDisciplina) {
        this.idDisciplina = idDisciplina;
    }

    public TipoVinculo getTipoVinculo() {
        return tipoVinculo;
    }

    public void setTipoVinculo(TipoVinculo tipoVinculo) {
        this.tipoVinculo = tipoVinculo;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public void setAtivo(boolean ativo) {
        this.ativo = ativo;
    }

    public LocalDate getDataInicioAcesso() {
        return dataInicioAcesso;
    }

    public void setDataInicioAcesso(LocalDate dataInicioAcesso) {
        this.dataInicioAcesso = dataInicioAcesso;
    }

    public LocalDate getDataFimAcesso() {
        return dataFimAcesso;
    }

    public void setDataFimAcesso(LocalDate dataFimAcesso) {
        this.dataFimAcesso = dataFimAcesso;
    }

    public Instant getDataVinculo() {
        return dataVinculo;
    }

    public void setDataVinculo(Instant dataVinculo) {
        this.dataVinculo = dataVinculo;
    }

    public Instant getExcluidoEm() {
        return excluidoEm;
    }

    public void setExcluidoEm(Instant excluidoEm) {
        this.excluidoEm = excluidoEm;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof DocenteLaboratorioJpaEntity other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
