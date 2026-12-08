package ifce.sglif.backend.ordensservico.infrastructure;

import ifce.sglif.backend.ordensservico.domain.StatusReparo;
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
@Table(name = "ordem_servico")
public class OrdemServicoJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_os")
    private Long id;

    @Column(name = "id_chamado", nullable = false, unique = true)
    private Long idChamado;

    @Column(name = "id_tecnico", nullable = false)
    private Long idTecnico;

    @Column(name = "diagnostico_tecnico", columnDefinition = "text")
    private String diagnosticoTecnico;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_reparo", nullable = false, length = 25)
    private StatusReparo statusReparo;

    @Column(name = "data_inicio", nullable = false)
    private Instant dataInicio;

    @Column(name = "pausa_iniciada_em")
    private Instant pausaIniciadaEm;

    @Column(name = "tempo_pausado_segundos", nullable = false)
    private long tempoPausadoSegundos;

    @Column(name = "data_fim")
    private Instant dataFim;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    protected OrdemServicoJpaEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getIdChamado() {
        return idChamado;
    }

    public void setIdChamado(Long idChamado) {
        this.idChamado = idChamado;
    }

    public Long getIdTecnico() {
        return idTecnico;
    }

    public void setIdTecnico(Long idTecnico) {
        this.idTecnico = idTecnico;
    }

    public String getDiagnosticoTecnico() {
        return diagnosticoTecnico;
    }

    public void setDiagnosticoTecnico(String diagnosticoTecnico) {
        this.diagnosticoTecnico = diagnosticoTecnico;
    }

    public StatusReparo getStatusReparo() {
        return statusReparo;
    }

    public void setStatusReparo(StatusReparo statusReparo) {
        this.statusReparo = statusReparo;
    }

    public Instant getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(Instant dataInicio) {
        this.dataInicio = dataInicio;
    }

    public Instant getPausaIniciadaEm() {
        return pausaIniciadaEm;
    }

    public void setPausaIniciadaEm(Instant pausaIniciadaEm) {
        this.pausaIniciadaEm = pausaIniciadaEm;
    }

    public long getTempoPausadoSegundos() {
        return tempoPausadoSegundos;
    }

    public void setTempoPausadoSegundos(long tempoPausadoSegundos) {
        this.tempoPausadoSegundos = tempoPausadoSegundos;
    }

    public Instant getDataFim() {
        return dataFim;
    }

    public void setDataFim(Instant dataFim) {
        this.dataFim = dataFim;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }

    public void setAtualizadoEm(Instant atualizadoEm) {
        this.atualizadoEm = atualizadoEm;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof OrdemServicoJpaEntity other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
