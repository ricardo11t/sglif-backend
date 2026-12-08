package ifce.sglif.backend.inventario.infrastructure;

import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "equipamento_ativo")
public class EquipamentoAtivoJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_equipamento")
    private Long id;

    @Column(name = "id_laboratorio", nullable = false)
    private Long idLaboratorio;

    @Column(name = "numero_patrimonio", length = 50)
    private String numeroPatrimonio;

    @Column(name = "tag_interna", length = 50)
    private String tagInterna;

    @Column(name = "categoria", nullable = false, length = 40)
    private String categoria;

    @Column(name = "fabricante_modelo", length = 100)
    private String fabricanteModelo;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_operacional", nullable = false, length = 25)
    private StatusOperacionalEquipamento statusOperacional;

    @Column(name = "data_cadastro", nullable = false)
    private Instant dataCadastro;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Column(name = "excluido_em")
    private Instant excluidoEm;

    protected EquipamentoAtivoJpaEntity() {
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

    public String getNumeroPatrimonio() {
        return numeroPatrimonio;
    }

    public void setNumeroPatrimonio(String numeroPatrimonio) {
        this.numeroPatrimonio = numeroPatrimonio;
    }

    public String getTagInterna() {
        return tagInterna;
    }

    public void setTagInterna(String tagInterna) {
        this.tagInterna = tagInterna;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public String getFabricanteModelo() {
        return fabricanteModelo;
    }

    public void setFabricanteModelo(String fabricanteModelo) {
        this.fabricanteModelo = fabricanteModelo;
    }

    public StatusOperacionalEquipamento getStatusOperacional() {
        return statusOperacional;
    }

    public void setStatusOperacional(StatusOperacionalEquipamento statusOperacional) {
        this.statusOperacional = statusOperacional;
    }

    public Instant getDataCadastro() {
        return dataCadastro;
    }

    public void setDataCadastro(Instant dataCadastro) {
        this.dataCadastro = dataCadastro;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public void setAtualizadoEm(Instant atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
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
        if (!(o instanceof EquipamentoAtivoJpaEntity other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
