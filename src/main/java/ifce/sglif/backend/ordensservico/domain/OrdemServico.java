package ifce.sglif.backend.ordensservico.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Duration;
import java.time.Instant;
import java.util.Objects;

public class OrdemServico {

    public static final String MSG_UC08_E2_DIAGNOSTICO_OBRIGATORIO =
            "Campo Obrigatório: O registro de diagnóstico técnico deve ser preenchido";

    private final Long id;
    private final Long idChamado;
    private final Long idTecnico;
    private String diagnosticoTecnico;
    private StatusReparo statusReparo;
    private final Instant dataInicio;
    private Instant pausaIniciadaEm;
    private long tempoPausadoSegundos;
    private Instant dataFim;
    private Instant atualizadoEm;

    private OrdemServico(
            Long id,
            Long idChamado,
            Long idTecnico,
            String diagnosticoTecnico,
            StatusReparo statusReparo,
            Instant dataInicio,
            Instant pausaIniciadaEm,
            long tempoPausadoSegundos,
            Instant dataFim,
            Instant atualizadoEm) {
        this.id = id;
        this.idChamado = Objects.requireNonNull(idChamado, "idChamado obrigatório");
        this.idTecnico = Objects.requireNonNull(idTecnico, "idTecnico obrigatório");
        this.diagnosticoTecnico = normalizeNullable(diagnosticoTecnico);
        this.statusReparo = Objects.requireNonNull(statusReparo, "statusReparo obrigatório");
        this.dataInicio = Objects.requireNonNull(dataInicio, "dataInicio obrigatório");
        this.pausaIniciadaEm = pausaIniciadaEm;
        if (tempoPausadoSegundos < 0) {
            throw new IllegalArgumentException("tempoPausadoSegundos não pode ser negativo");
        }
        this.tempoPausadoSegundos = tempoPausadoSegundos;
        this.dataFim = dataFim;
        this.atualizadoEm = Objects.requireNonNull(atualizadoEm, "atualizadoEm obrigatório");
    }

    public static OrdemServico abrir(Long idChamado, Long idTecnico, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        return new OrdemServico(
                null,
                idChamado,
                idTecnico,
                null,
                StatusReparo.EM_REPARO,
                agora,
                null,
                0L,
                null,
                agora);
    }

    public static OrdemServico reconstituir(
            Long id,
            Long idChamado,
            Long idTecnico,
            String diagnosticoTecnico,
            StatusReparo statusReparo,
            Instant dataInicio,
            Instant pausaIniciadaEm,
            long tempoPausadoSegundos,
            Instant dataFim,
            Instant atualizadoEm) {
        return new OrdemServico(
                id,
                idChamado,
                idTecnico,
                diagnosticoTecnico,
                statusReparo,
                dataInicio,
                pausaIniciadaEm,
                tempoPausadoSegundos,
                dataFim,
                atualizadoEm);
    }

    public void atualizarDiagnostico(String diagnostico, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.statusReparo == StatusReparo.FINALIZADO) {
            throw new BusinessRuleException(
                    "OS_FINALIZADA",
                    "Não é possível alterar o diagnóstico após o encerramento da Ordem de Serviço.");
        }
        if (diagnostico == null || diagnostico.trim().isEmpty()) {
            throw new BusinessRuleException(
                    "DIAGNOSTICO_OBRIGATORIO",
                    MSG_UC08_E2_DIAGNOSTICO_OBRIGATORIO);
        }
        this.diagnosticoTecnico = diagnostico.trim();
        this.atualizadoEm = agora;
    }

    public OrdemServicoPausa pausarParaAguardarPeca(String motivo, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.statusReparo == StatusReparo.AGUARDANDO_PECA) {
            throw new BusinessRuleException(
                    "OS_JA_PAUSADA",
                    "A Ordem de Serviço já encontra-se pausada aguardando peça.");
        }
        if (this.statusReparo == StatusReparo.FINALIZADO) {
            throw new BusinessRuleException(
                    "OS_FINALIZADA",
                    "Ordens de Serviço finalizadas não podem ser pausadas.");
        }
        OrdemServicoPausa pausa = OrdemServicoPausa.criar(
                Objects.requireNonNull(this.id, "id obrigatório para registrar pausa"),
                motivo,
                agora);
        this.statusReparo = StatusReparo.AGUARDANDO_PECA;
        this.pausaIniciadaEm = agora;
        this.atualizadoEm = agora;
        return pausa;
    }

    public long retomarReparo(Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.statusReparo != StatusReparo.AGUARDANDO_PECA || this.pausaIniciadaEm == null) {
            throw new BusinessRuleException(
                    "OS_NAO_PAUSADA",
                    "Apenas Ordens de Serviço em AGUARDANDO_PECA podem retomar o reparo.");
        }
        long deltaSegundos = Math.max(0L, Duration.between(this.pausaIniciadaEm, agora).getSeconds());
        this.tempoPausadoSegundos += deltaSegundos;
        this.pausaIniciadaEm = null;
        this.statusReparo = StatusReparo.EM_REPARO;
        this.atualizadoEm = agora;
        return deltaSegundos;
    }

    public void garantirAbertaParaBaixaPeca() {
        if (this.statusReparo == StatusReparo.FINALIZADO) {
            throw new BusinessRuleException(
                    "OS_FINALIZADA",
                    "Não é possível registrar baixa de peças em Ordem de Serviço finalizada.");
        }
    }

    public void encerrar(String diagnosticoOpcional, Instant agora) {
        Objects.requireNonNull(agora, "agora obrigatório");
        if (this.statusReparo == StatusReparo.FINALIZADO) {
            throw new BusinessRuleException(
                    "OS_JA_FINALIZADA",
                    "Esta Ordem de Serviço já foi finalizada.");
        }
        if (this.statusReparo == StatusReparo.AGUARDANDO_PECA) {
            throw new BusinessRuleException(
                    "OS_AGUARDANDO_PECA",
                    "Retome o reparo (EM_REPARO) antes de encerrar a Ordem de Serviço.");
        }
        if (diagnosticoOpcional != null && !diagnosticoOpcional.trim().isEmpty()) {
            this.diagnosticoTecnico = diagnosticoOpcional.trim();
        }
        if (this.diagnosticoTecnico == null || this.diagnosticoTecnico.isBlank()) {
            throw new BusinessRuleException(
                    "DIAGNOSTICO_OBRIGATORIO",
                    MSG_UC08_E2_DIAGNOSTICO_OBRIGATORIO);
        }
        this.statusReparo = StatusReparo.FINALIZADO;
        this.dataFim = agora;
        this.atualizadoEm = agora;
    }

    public long calcularTempoBrutoSegundos(Instant referenciaAgora) {
        Instant fim = this.dataFim != null ? this.dataFim : Objects.requireNonNull(referenciaAgora);
        return Math.max(0L, Duration.between(this.dataInicio, fim).getSeconds());
    }

    public long calcularTempoPausadoTotalSegundos(Instant referenciaAgora) {
        long extraEmAberto = 0L;
        if (this.statusReparo == StatusReparo.AGUARDANDO_PECA && this.pausaIniciadaEm != null) {
            Instant ref = Objects.requireNonNull(referenciaAgora);
            extraEmAberto = Math.max(0L, Duration.between(this.pausaIniciadaEm, ref).getSeconds());
        }
        return this.tempoPausadoSegundos + extraEmAberto;
    }

    public long calcularTempoLiquidoReparoSegundos(Instant referenciaAgora) {
        long bruto = calcularTempoBrutoSegundos(referenciaAgora);
        long pausado = calcularTempoPausadoTotalSegundos(referenciaAgora);
        return Math.max(0L, bruto - pausado);
    }

    private static String normalizeNullable(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    public Long getId() {
        return id;
    }

    public Long getIdChamado() {
        return idChamado;
    }

    public Long getIdTecnico() {
        return idTecnico;
    }

    public String getDiagnosticoTecnico() {
        return diagnosticoTecnico;
    }

    public StatusReparo getStatusReparo() {
        return statusReparo;
    }

    public Instant getDataInicio() {
        return dataInicio;
    }

    public Instant getPausaIniciadaEm() {
        return pausaIniciadaEm;
    }

    public long getTempoPausadoSegundos() {
        return tempoPausadoSegundos;
    }

    public Instant getDataFim() {
        return dataFim;
    }

    public Instant getAtualizadoEm() {
        return atualizadoEm;
    }
}
