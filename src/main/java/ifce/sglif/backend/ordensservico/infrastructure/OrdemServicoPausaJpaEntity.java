package ifce.sglif.backend.ordensservico.infrastructure;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "ordem_servico_pausa")
public class OrdemServicoPausaJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pausa")
    private Long id;

    @Column(name = "id_os", nullable = false)
    private Long idOs;

    @Column(name = "motivo", nullable = false, length = 255)
    private String motivo;

    @Column(name = "inicio_pausa", nullable = false)
    private Instant inicioPausa;

    @Column(name = "fim_pausa")
    private Instant fimPausa;

    protected OrdemServicoPausaJpaEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getIdOs() {
        return idOs;
    }

    public void setIdOs(Long idOs) {
        this.idOs = idOs;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public Instant getInicioPausa() {
        return inicioPausa;
    }

    public void setInicioPausa(Instant inicioPausa) {
        this.inicioPausa = inicioPausa;
    }

    public Instant getFimPausa() {
        return fimPausa;
    }

    public void setFimPausa(Instant fimPausa) {
        this.fimPausa = fimPausa;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OrdemServicoPausaJpaEntity other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
