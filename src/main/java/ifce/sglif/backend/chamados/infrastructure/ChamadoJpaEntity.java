package ifce.sglif.backend.chamados.infrastructure;

import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.PrioridadeChamado;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.chamados.domain.TipoChamado;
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
@Table(name = "chamado")
public class ChamadoJpaEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_chamado")
    private Long id;

    @Column(name = "protocolo", nullable = false, length = 25)
    private String protocolo;

    @Enumerated(EnumType.STRING)
    @Column(name = "categoria_problema", nullable = false, length = 25)
    private CategoriaProblema categoriaProblema;

    @Column(name = "id_docente_presente")
    private Long idDocentePresente;

    @Column(name = "id_solicitante", nullable = false)
    private Long idSolicitante;

    @Column(name = "id_tecnico_atribuido")
    private Long idTecnicoAtribuido;

    @Column(name = "id_lab_origem", nullable = false)
    private Long idLabOrigem;

    @Column(name = "id_lab_destino")
    private Long idLabDestino;

    @Column(name = "id_equipamento")
    private Long idEquipamento;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_chamado", nullable = false, length = 25)
    private TipoChamado tipoChamado;

    @Enumerated(EnumType.STRING)
    @Column(name = "prioridade", nullable = false, length = 15)
    private PrioridadeChamado prioridade;

    @Enumerated(EnumType.STRING)
    @Column(name = "status_chamado", nullable = false, length = 30)
    private StatusChamado statusChamado;

    @Column(name = "descricao_justificativa", nullable = false, columnDefinition = "text")
    private String descricaoJustificativa;

    @Column(name = "motivo_cancelamento", columnDefinition = "text")
    private String motivoCancelamento;

    @Column(name = "periodo_acesso_inicio")
    private LocalDate periodoAcessoInicio;

    @Column(name = "periodo_acesso_fim")
    private LocalDate periodoAcessoFim;

    @Column(name = "data_abertura", nullable = false)
    private Instant dataAbertura;

    @Column(name = "data_triagem")
    private Instant dataTriagem;

    @Column(name = "data_fechamento")
    private Instant dataFechamento;

    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    protected ChamadoJpaEntity() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProtocolo() {
        return protocolo;
    }

    public void setProtocolo(String protocolo) {
        this.protocolo = protocolo;
    }

    public CategoriaProblema getCategoriaProblema() {
        return categoriaProblema;
    }

    public void setCategoriaProblema(CategoriaProblema categoriaProblema) {
        this.categoriaProblema = categoriaProblema;
    }

    public Long getIdDocentePresente() {
        return idDocentePresente;
    }

    public void setIdDocentePresente(Long idDocentePresente) {
        this.idDocentePresente = idDocentePresente;
    }

    public Long getIdSolicitante() {
        return idSolicitante;
    }

    public void setIdSolicitante(Long idSolicitante) {
        this.idSolicitante = idSolicitante;
    }

    public Long getIdTecnicoAtribuido() {
        return idTecnicoAtribuido;
    }

    public void setIdTecnicoAtribuido(Long idTecnicoAtribuido) {
        this.idTecnicoAtribuido = idTecnicoAtribuido;
    }

    public Long getIdLabOrigem() {
        return idLabOrigem;
    }

    public void setIdLabOrigem(Long idLabOrigem) {
        this.idLabOrigem = idLabOrigem;
    }

    public Long getIdLabDestino() {
        return idLabDestino;
    }

    public void setIdLabDestino(Long idLabDestino) {
        this.idLabDestino = idLabDestino;
    }

    public Long getIdEquipamento() {
        return idEquipamento;
    }

    public void setIdEquipamento(Long idEquipamento) {
        this.idEquipamento = idEquipamento;
    }

    public TipoChamado getTipoChamado() {
        return tipoChamado;
    }

    public void setTipoChamado(TipoChamado tipoChamado) {
        this.tipoChamado = tipoChamado;
    }

    public PrioridadeChamado getPrioridade() {
        return prioridade;
    }

    public void setPrioridade(PrioridadeChamado prioridade) {
        this.prioridade = prioridade;
    }

    public StatusChamado getStatusChamado() {
        return statusChamado;
    }

    public void setStatusChamado(StatusChamado statusChamado) {
        this.statusChamado = statusChamado;
    }

    public String getDescricaoJustificativa() {
        return descricaoJustificativa;
    }

    public void setDescricaoJustificativa(String descricaoJustificativa) {
        this.descricaoJustificativa = descricaoJustificativa;
    }

    public String getMotivoCancelamento() {
        return motivoCancelamento;
    }

    public void setMotivoCancelamento(String motivoCancelamento) {
        this.motivoCancelamento = motivoCancelamento;
    }

    public LocalDate getPeriodoAcessoInicio() {
        return periodoAcessoInicio;
    }

    public void setPeriodoAcessoInicio(LocalDate periodoAcessoInicio) {
        this.periodoAcessoInicio = periodoAcessoInicio;
    }

    public LocalDate getPeriodoAcessoFim() {
        return periodoAcessoFim;
    }

    public void setPeriodoAcessoFim(LocalDate periodoAcessoFim) {
        this.periodoAcessoFim = periodoAcessoFim;
    }

    public Instant getDataAbertura() {
        return dataAbertura;
    }

    public void setDataAbertura(Instant dataAbertura) {
        this.dataAbertura = dataAbertura;
    }

    public Instant getDataTriagem() {
        return dataTriagem;
    }

    public void setDataTriagem(Instant dataTriagem) {
        this.dataTriagem = dataTriagem;
    }

    public Instant getDataFechamento() {
        return dataFechamento;
    }

    public void setDataFechamento(Instant dataFechamento) {
        this.dataFechamento = dataFechamento;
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
        if (!(o instanceof ChamadoJpaEntity other)) {
            return false;
        }
        return id != null && Objects.equals(id, other.id);
    }

    @Override
    public int hashCode() {
        return getClass().hashCode();
    }
}
