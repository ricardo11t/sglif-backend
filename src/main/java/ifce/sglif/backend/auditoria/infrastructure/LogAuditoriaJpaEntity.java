package ifce.sglif.backend.auditoria.infrastructure;

import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import org.hibernate.annotations.Immutable;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Immutable
@Table(name = "log_auditoria")
public class LogAuditoriaJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_log")
    private Long id;

    @Column(name = "id_usuario", nullable = false)
    private Long idUsuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "acao_realizada", nullable = false, length = 50)
    private AcaoAuditoria acaoRealizada;

    @Column(name = "entidade_afetada", nullable = false, length = 50)
    private String entidadeAfetada;

    @Column(name = "id_registro_afetado", nullable = false)
    private Long idRegistroAfetado;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "detalhes_json", columnDefinition = "jsonb")
    private String detalhesJson;

    @Column(name = "timestamp_exato", nullable = false)
    private Instant timestampExato;

    @Column(name = "ip_origem", length = 45)
    private String ipOrigem;

    protected LogAuditoriaJpaEntity() {
    }

    public Long getId() {
        return id;
    }

    public Long getIdUsuario() {
        return idUsuario;
    }

    public void setIdUsuario(Long idUsuario) {
        this.idUsuario = idUsuario;
    }

    public AcaoAuditoria getAcaoRealizada() {
        return acaoRealizada;
    }

    public void setAcaoRealizada(AcaoAuditoria acaoRealizada) {
        this.acaoRealizada = acaoRealizada;
    }

    public String getEntidadeAfetada() {
        return entidadeAfetada;
    }

    public void setEntidadeAfetada(String entidadeAfetada) {
        this.entidadeAfetada = entidadeAfetada;
    }

    public Long getIdRegistroAfetado() {
        return idRegistroAfetado;
    }

    public void setIdRegistroAfetado(Long idRegistroAfetado) {
        this.idRegistroAfetado = idRegistroAfetado;
    }

    public String getDetalhesJson() {
        return detalhesJson;
    }

    public void setDetalhesJson(String detalhesJson) {
        this.detalhesJson = detalhesJson;
    }

    public Instant getTimestampExato() {
        return timestampExato;
    }

    public void setTimestampExato(Instant timestampExato) {
        this.timestampExato = timestampExato;
    }

    public String getIpOrigem() {
        return ipOrigem;
    }

    public void setIpOrigem(String ipOrigem) {
        this.ipOrigem = ipOrigem;
    }
}
