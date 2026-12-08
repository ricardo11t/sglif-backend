package ifce.sglif.backend.inventario.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class EquipamentoAtivoTest {

    private static final Instant AGORA = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void deveExigirPatrimonioOuTagInternaEPreservarTagAoAtualizar() {
        assertThatThrownBy(() -> EquipamentoAtivo.criar(1L, "   ", " ", "Desktop", "Dell", AGORA))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("patrimônio ou tag interna");

        EquipamentoAtivo eq = EquipamentoAtivo.criar(1L, " ", "SGLIF-TAG-000001", "Monitor", "LG 24", AGORA);
        assertThat(eq.getNumeroPatrimonio()).isNull();
        assertThat(eq.getTagInterna()).isEqualTo("SGLIF-TAG-000001");
        assertThat(eq.getStatusOperacional()).isEqualTo(StatusOperacionalEquipamento.OPERACIONAL);

        eq.atualizarDadosCadastrais("PAT-9001", null, "Monitor LED", "LG 24 Polegadas", AGORA.plusSeconds(60));
        assertThat(eq.getNumeroPatrimonio()).isEqualTo("PAT-9001");
        assertThat(eq.getTagInterna()).isEqualTo("SGLIF-TAG-000001");
    }

    @Test
    void deveAplicarRegrasDe02EMensagensUc06E1E2NaMovimentacao() {
        EquipamentoAtivo eq = EquipamentoAtivo.criar(1L, "PAT-100", null, "Switch", "Cisco", AGORA);

        // UC06-E1: destino INATIVO
        assertThatThrownBy(() -> eq.iniciarTransferencia(2L, StatusLaboratorio.INATIVO, false, AGORA))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining(EquipamentoAtivo.MSG_UC06_E1_DESTINO_INATIVO);

        // UC06-E2: OS aberta bloqueia mesmo antes de mudar status para EM_MANUTENCAO
        assertThatThrownBy(() -> eq.iniciarTransferencia(2L, StatusLaboratorio.ATIVO, true, AGORA))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining(EquipamentoAtivo.MSG_UC06_E2_EM_MANUTENCAO);

        // Mesma origem e destino
        assertThatThrownBy(() -> eq.iniciarTransferencia(1L, StatusLaboratorio.ATIVO, false, AGORA))
                .isInstanceOf(BusinessRuleException.class);

        // Fluxo válido UC06: origem mantida até confirmar recebimento
        eq.iniciarTransferencia(2L, StatusLaboratorio.ATIVO, false, AGORA.plusSeconds(10));
        assertThat(eq.getStatusOperacional()).isEqualTo(StatusOperacionalEquipamento.EM_TRANSFERENCIA);
        assertThat(eq.getIdLaboratorio()).isEqualTo(1L);

        // Baixa lógica bloqueada em transferência
        assertThatThrownBy(() -> eq.inativar(false, AGORA.plusSeconds(20)))
                .isInstanceOf(BusinessRuleException.class);

        eq.concluirTransferencia(2L, AGORA.plusSeconds(30));
        assertThat(eq.getIdLaboratorio()).isEqualTo(2L);
        assertThat(eq.getStatusOperacional()).isEqualTo(StatusOperacionalEquipamento.OPERACIONAL);
    }

    @Test
    void deveBloquearMovimentacaoEInativacaoQuandoEmManutencao() {
        EquipamentoAtivo emManutencao = EquipamentoAtivo.reconstituir(
                9L,
                1L,
                "PAT-999",
                null,
                "Projetor",
                "Epson",
                StatusOperacionalEquipamento.EM_MANUTENCAO,
                AGORA,
                AGORA,
                null);

        assertThatThrownBy(() -> emManutencao.iniciarTransferencia(2L, StatusLaboratorio.ATIVO, false, AGORA))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining(EquipamentoAtivo.MSG_UC06_E2_EM_MANUTENCAO);

        assertThatThrownBy(() -> emManutencao.inativar(false, AGORA))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(emManutencao.podeSerAvaliadoEmChecklist()).isFalse();
        assertThatThrownBy(() -> emManutencao.marcarOperacional(AGORA))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deveExecutarCicloDeManutencaoDe02ECriticarTransicoesInvalidas() {
        EquipamentoAtivo eq = EquipamentoAtivo.criar(1L, "PAT-700", null, "Osciloscópio", "Tektronix", AGORA);

        assertThatThrownBy(() -> eq.concluirManutencao(AGORA.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);

        eq.iniciarManutencao(AGORA.plusSeconds(20));
        assertThat(eq.getStatusOperacional()).isEqualTo(StatusOperacionalEquipamento.EM_MANUTENCAO);

        eq.concluirManutencao(AGORA.plusSeconds(40));
        assertThat(eq.getStatusOperacional()).isEqualTo(StatusOperacionalEquipamento.OPERACIONAL);

        eq.inativar(false, AGORA.plusSeconds(50));
        assertThatThrownBy(() -> eq.iniciarManutencao(AGORA.plusSeconds(60)))
                .isInstanceOf(BusinessRuleException.class);

        EquipamentoAtivo transferindo = EquipamentoAtivo.criar(1L, "PAT-701", null, "Switch", "TP-Link", AGORA);
        transferindo.iniciarTransferencia(2L, StatusLaboratorio.ATIVO, false, AGORA.plusSeconds(10));
        assertThatThrownBy(() -> transferindo.iniciarManutencao(AGORA.plusSeconds(20)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
