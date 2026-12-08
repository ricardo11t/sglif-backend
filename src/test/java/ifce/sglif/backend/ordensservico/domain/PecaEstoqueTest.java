package ifce.sglif.backend.ordensservico.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class PecaEstoqueTest {

    private static final Instant AGORA = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void deveNormalizarSkuControlarSaldoEBloquearBaixaInsuficienteOuInativa() {
        PecaEstoque peca = PecaEstoque.criar("  hdmi-20m ", "Cabo HDMI 2.0 2m", "Cabos", 5, 2, AGORA);
        assertThat(peca.getCodigoSku()).isEqualTo("HDMI-20M");
        assertThat(peca.isAtivo()).isTrue();
        assertThat(peca.getExcluidoEm()).isNull();

        peca.adicionarEstoque(3, AGORA.plusSeconds(30));
        assertThat(peca.getQuantidadeDisponivel()).isEqualTo(8);

        peca.baixarEstoque(6, AGORA.plusSeconds(60));
        assertThat(peca.getQuantidadeDisponivel()).isEqualTo(2);

        assertThatThrownBy(() -> peca.baixarEstoque(3, AGORA.plusSeconds(90)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("AGUARDANDO_PECA");

        Instant inativadaEm = AGORA.plusSeconds(120);
        peca.inativar(inativadaEm);
        assertThat(peca.isAtivo()).isFalse();
        assertThat(peca.getExcluidoEm()).isEqualTo(inativadaEm);

        assertThatThrownBy(() -> peca.adicionarEstoque(1, inativadaEm.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> peca.baixarEstoque(1, inativadaEm.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> peca.inativar(inativadaEm.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);
    }
}
