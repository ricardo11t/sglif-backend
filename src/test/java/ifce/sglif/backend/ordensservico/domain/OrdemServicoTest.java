package ifce.sglif.backend.ordensservico.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class OrdemServicoTest {

    private static final Instant INICIO = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void deveAcumularPausasDeMttrECalcularTempoLiquidoExatamenteConformeDe03() {
        OrdemServico os = OrdemServico.reconstituir(
                10L, 100L, 5L, null, StatusReparo.EM_REPARO, INICIO, null, 0L, null, INICIO);

        // 1a pausa aos 600s com duração de 180s
        Instant pausa1Inicio = INICIO.plusSeconds(600);
        OrdemServicoPausa pausa1 = os.pausarParaAguardarPeca("Aguardando fonte ATX 500W", pausa1Inicio);
        assertThat(os.getStatusReparo()).isEqualTo(StatusReparo.AGUARDANDO_PECA);
        assertThat(os.getPausaIniciadaEm()).isEqualTo(pausa1Inicio);
        assertThat(pausa1.getFimPausa()).isNull();

        // Dupla pausa rejeitada
        assertThatThrownBy(() -> os.pausarParaAguardarPeca("Outro motivo", pausa1Inicio.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);

        // Encerramento enquanto AGUARDANDO_PECA rejeitado
        assertThatThrownBy(() -> os.encerrar("Diagnóstico pronto", pausa1Inicio.plusSeconds(20)))
                .isInstanceOf(BusinessRuleException.class);

        // Retomada aos 780s (delta = 180s)
        Instant pausa1Fim = INICIO.plusSeconds(780);
        long delta1 = os.retomarReparo(pausa1Fim);
        OrdemServicoPausa pausa1Fechada = pausa1.fechar(pausa1Fim);
        assertThat(delta1).isEqualTo(180L);
        assertThat(pausa1Fechada.calcularDuracaoSegundos(pausa1Fim)).isEqualTo(180L);
        assertThat(os.getStatusReparo()).isEqualTo(StatusReparo.EM_REPARO);
        assertThat(os.getPausaIniciadaEm()).isNull();
        assertThat(os.getTempoPausadoSegundos()).isEqualTo(180L);

        // 2a pausa aos 900s, checando cálculo com pausa ainda aberta aos 1020s (extra = 120s)
        Instant pausa2Inicio = INICIO.plusSeconds(900);
        os.pausarParaAguardarPeca("Aguardando cabo HDMI", pausa2Inicio);
        assertThat(os.calcularTempoBrutoSegundos(INICIO.plusSeconds(1020))).isEqualTo(1020L);
        assertThat(os.calcularTempoPausadoTotalSegundos(INICIO.plusSeconds(1020))).isEqualTo(300L);
        assertThat(os.calcularTempoLiquidoReparoSegundos(INICIO.plusSeconds(1020))).isEqualTo(720L);

        long delta2 = os.retomarReparo(INICIO.plusSeconds(1020));
        assertThat(delta2).isEqualTo(120L);
        assertThat(os.getTempoPausadoSegundos()).isEqualTo(300L);

        // Encerramento final aos 1500s -> bruto 1500s, pausado 300s, líquido 1200s
        Instant fim = INICIO.plusSeconds(1500);
        os.encerrar("Substituída fonte ATX e cabo HDMI; testes OK.", fim);
        assertThat(os.getStatusReparo()).isEqualTo(StatusReparo.FINALIZADO);
        assertThat(os.getDataFim()).isEqualTo(fim);
        assertThat(os.calcularTempoBrutoSegundos(fim.plusSeconds(500))).isEqualTo(1500L);
        assertThat(os.calcularTempoPausadoTotalSegundos(fim.plusSeconds(500))).isEqualTo(300L);
        assertThat(os.calcularTempoLiquidoReparoSegundos(fim.plusSeconds(500))).isEqualTo(1200L);
    }

    @Test
    void deveBloquearEncerramentoSemDiagnosticoComMensagemLiteralUc08E2EMutacaoPosFinalizado() {
        OrdemServico os = OrdemServico.abrir(101L, 5L, INICIO);

        assertThatThrownBy(() -> os.encerrar("   ", INICIO.plusSeconds(120)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining(OrdemServico.MSG_UC08_E2_DIAGNOSTICO_OBRIGATORIO);

        assertThatThrownBy(() -> os.atualizarDiagnostico("   ", INICIO.plusSeconds(120)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining(OrdemServico.MSG_UC08_E2_DIAGNOSTICO_OBRIGATORIO);

        os.atualizarDiagnostico("Limpeza interna dos contatos de RAM.", INICIO.plusSeconds(180));
        os.encerrar(null, INICIO.plusSeconds(240));

        assertThatThrownBy(() -> os.garantirAbertaParaBaixaPeca())
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> os.atualizarDiagnostico("Novo texto", INICIO.plusSeconds(250)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> os.pausarParaAguardarPeca("Peça", INICIO.plusSeconds(250)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
