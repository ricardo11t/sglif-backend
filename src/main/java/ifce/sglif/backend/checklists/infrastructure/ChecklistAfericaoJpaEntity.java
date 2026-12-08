package ifce.sglif.backend.checklists.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "checklist_afericao")
public class ChecklistAfericaoJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_checklist")
    private Long id;

    @Column(name = "id_laboratorio", nullable = false)
    private Long idLaboratorio;

    @Column(name = "id_responsavel", nullable = false)
    private Long idResponsavel;

    @Column(name = "data_hora_checklist", nullable = false)
    private Instant dataHoraChecklist;

    @Column(name = "observacoes_gerais", columnDefinition = "text")
    private String observacoesGerais;

    protected ChecklistAfericaoJpaEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getIdLaboratorio() {
        return idLaboratorio;
    }

    public void setIdLaboratorio(Long idLaboratorio) {
        this.idLaboratorio = idLaboratorio;
    }

    public Long getIdResponsavel() {
        return idResponsavel;
    }

    public void setIdResponsavel(Long idResponsavel) {
        this.idResponsavel = idResponsavel;
    }

    public Instant getDataHoraChecklist() {
        return dataHoraChecklist;
    }

    public void setDataHoraChecklist(Instant dataHoraChecklist) {
        this.dataHoraChecklist = dataHoraChecklist;
    }

    public String getObservacoesGerais() {
        return observacoesGerais;
    }

    public void setObservacoesGerais(String observacoesGerais) {
        this.observacoesGerais = observacoesGerais;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ChecklistAfericaoJpaEntity other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
