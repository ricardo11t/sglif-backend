package ifce.sglif.backend.checklists.infrastructure;

import ifce.sglif.backend.checklists.domain.StatusItemChecklist;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Objects;

@Entity
@Table(name = "checklist_item")
public class ChecklistItemJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_item_checklist")
    private Long id;

    @Column(name = "id_checklist", nullable = false)
    private Long idChecklist;

    @Column(name = "id_equipamento", nullable = false)
    private Long idEquipamento;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_avaliado", nullable = false, length = 20)
    private StatusItemChecklist statusAvaliado;

    @Column(name = "observacao_tecnica", length = 255)
    private String observacaoTecnica;

    protected ChecklistItemJpaEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getIdChecklist() {
        return idChecklist;
    }

    public void setIdChecklist(Long idChecklist) {
        this.idChecklist = idChecklist;
    }

    public Long getIdEquipamento() {
        return idEquipamento;
    }

    public void setIdEquipamento(Long idEquipamento) {
        this.idEquipamento = idEquipamento;
    }

    public StatusItemChecklist getStatusAvaliado() {
        return statusAvaliado;
    }

    public void setStatusAvaliado(StatusItemChecklist statusAvaliado) {
        this.statusAvaliado = statusAvaliado;
    }

    public String getObservacaoTecnica() {
        return observacaoTecnica;
    }

    public void setObservacaoTecnica(String observacaoTecnica) {
        this.observacaoTecnica = observacaoTecnica;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ChecklistItemJpaEntity other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
