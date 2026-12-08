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
@Table(name = "baixa_peca")
public class BaixaPecaJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_baixa_peca")
    private Long id;

    @Column(name = "id_os", nullable = false)
    private Long idOs;

    @Column(name = "id_peca")
    private Long idPeca;

    @Column(name = "descricao_peca", nullable = false, length = 100)
    private String descricaoPeca;

    @Column(name = "quantidade", nullable = false)
    private int quantidade;

    @Column(name = "data_baixa", nullable = false)
    private Instant dataBaixa;

    protected BaixaPecaJpaEntity() {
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

    public Long getIdPeca() {
        return idPeca;
    }

    public void setIdPeca(Long idPeca) {
        this.idPeca = idPeca;
    }

    public String getDescricaoPeca() {
        return descricaoPeca;
    }

    public void setDescricaoPeca(String descricaoPeca) {
        this.descricaoPeca = descricaoPeca;
    }

    public int getQuantidade() {
        return quantidade;
    }

    public void setQuantidade(int quantidade) {
        this.quantidade = quantidade;
    }

    public Instant getDataBaixa() {
        return dataBaixa;
    }

    public void setDataBaixa(Instant dataBaixa) {
        this.dataBaixa = dataBaixa;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BaixaPecaJpaEntity other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
