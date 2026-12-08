package ifce.sglif.backend.laboratorios.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class VinculoDocenteTest {

    private static final Instant T0 = Instant.parse("2026-12-07T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-07T11:00:00Z");

    @Test
    void criaVinculoComDatasValidasERevogaUmaVez() {
        VinculoDocente vinculo = VinculoDocente.criar(
                10L,
                20L,
                null,
                TipoVinculo.SOLICITACAO_TEMPORARIA,
                LocalDate.of(2026, 12, 10),
                LocalDate.of(2026, 12, 20),
                T0);

        assertThat(vinculo.isAtivo()).isTrue();
        assertThat(vinculo.getExcluidoEm()).isNull();

        vinculo.revogar(T1);
        assertThat(vinculo.isAtivo()).isFalse();
        assertThat(vinculo.getExcluidoEm()).isEqualTo(T1);

        assertThatThrownBy(() -> vinculo.revogar(T1))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code")
                .isEqualTo("VINCULO_ALREADY_REVOKED");
    }

    @Test
    void validaPeriodoInvertidoEDisciplinaObrigatoria() {
        assertThatThrownBy(() -> VinculoDocente.criar(
                10L,
                20L,
                null,
                TipoVinculo.SOLICITACAO_TEMPORARIA,
                LocalDate.of(2026, 12, 20),
                LocalDate.of(2026, 12, 10),
                T0))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code")
                .isEqualTo("INVALID_ACCESS_PERIOD");

        assertThatThrownBy(() -> VinculoDocente.criar(
                10L,
                20L,
                null,
                TipoVinculo.DISCIPLINA,
                null,
                null,
                T0))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code")
                .isEqualTo("DISCIPLINA_REQUIRED");
    }
}
