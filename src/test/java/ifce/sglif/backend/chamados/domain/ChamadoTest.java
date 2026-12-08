package ifce.sglif.backend.chamados.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class ChamadoTest {

    private static final Instant AGORA = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void deveAbrirEConcluirMovimentacaoConformeDe01() {
        Chamado chamado = Chamado.abrirMovimentacao(
                "CHM-20261208-001",
                10L,
                1L,
                2L,
                50L,
                "Transferência para aula prática.",
                AGORA);

        assertThat(chamado.getTipoChamado()).isEqualTo(TipoChamado.MOVIMENTACAO);
        assertThat(chamado.getStatusChamado()).isEqualTo(StatusChamado.ABERTO);
        assertThat(chamado.getDataFechamento()).isNull();

        Instant fechamento = AGORA.plusSeconds(120);
        chamado.confirmarRecebimento(fechamento);

        assertThat(chamado.getStatusChamado()).isEqualTo(StatusChamado.CONCLUIDO);
        assertThat(chamado.getDataFechamento()).isEqualTo(fechamento);

        assertThatThrownBy(() -> chamado.confirmarRecebimento(fechamento.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> chamado.cancelar("Tentativa após conclusão", fechamento.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deveExigirMotivoObrigatorioAoCancelarChamado() {
        Chamado chamado = Chamado.abrirMovimentacao(
                "CHM-20261208-002",
                10L,
                1L,
                2L,
                50L,
                "Remanejamento solicitado.",
                AGORA);

        assertThatThrownBy(() -> chamado.cancelar("   ", AGORA.plusSeconds(30)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("motivo do cancelamento");

        Instant canceladoEm = AGORA.plusSeconds(60);
        chamado.cancelar("Aula movida para o bloco origem.", canceladoEm);

        assertThat(chamado.getStatusChamado()).isEqualTo(StatusChamado.CANCELADO);
        assertThat(chamado.getMotivoCancelamento()).isEqualTo("Aula movida para o bloco origem.");
        assertThat(chamado.getDataFechamento()).isEqualTo(canceladoEm);
    }

    @Test
    void deveRejeitarConfirmacaoRecebimentoEmChamadoDeManutencao() {
        Chamado manutencao = Chamado.abrirManutencaoAutomatica(
                "CHM-20261208-003",
                10L,
                1L,
                50L,
                CategoriaProblema.HARDWARE,
                "Fonte não liga.",
                AGORA);

        assertThat(manutencao.getTipoChamado()).isEqualTo(TipoChamado.MANUTENCAO);
        assertThat(manutencao.getStatusChamado()).isEqualTo(StatusChamado.ABERTO);

        assertThatThrownBy(() -> manutencao.confirmarRecebimento(AGORA.plusSeconds(15)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
