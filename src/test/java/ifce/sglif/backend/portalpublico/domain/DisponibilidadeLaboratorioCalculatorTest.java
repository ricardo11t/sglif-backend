package ifce.sglif.backend.portalpublico.domain;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class DisponibilidadeLaboratorioCalculatorTest {

    @Test
    void deveDerivarEstadoOperacionalDe05EMensagemLiteralUc09E1() {
        assertThat(DisponibilidadeLaboratorioCalculator.calcularEstado("ATIVO", 0, 0, 0))
                .isEqualTo(EstadoOperacionalLaboratorio.OPERACIONAL);

        assertThat(DisponibilidadeLaboratorioCalculator.calcularEstado("ATIVO", 1, 0, 0))
                .isEqualTo(EstadoOperacionalLaboratorio.MANUTENCAO_PARCIAL);
        assertThat(DisponibilidadeLaboratorioCalculator.calcularEstado("ATIVO", 0, 1, 0))
                .isEqualTo(EstadoOperacionalLaboratorio.MANUTENCAO_PARCIAL);
        assertThat(DisponibilidadeLaboratorioCalculator.calcularEstado("ATIVO", 0, 0, 2))
                .isEqualTo(EstadoOperacionalLaboratorio.MANUTENCAO_PARCIAL);

        assertThat(DisponibilidadeLaboratorioCalculator.calcularEstado("INATIVO", 0, 0, 0))
                .isEqualTo(EstadoOperacionalLaboratorio.INTERDITADO);

        assertThat(DisponibilidadeLaboratorioCalculator.formatarMensagemIndisponibilidade(
                EstadoOperacionalLaboratorio.OPERACIONAL, null)).isNull();

        assertThat(DisponibilidadeLaboratorioCalculator.formatarMensagemIndisponibilidade(
                EstadoOperacionalLaboratorio.INTERDITADO, LocalDate.of(2027, 2, 15)))
                .isEqualTo("Este laboratório encontra-se temporariamente fechado para reformas/manutenção geral. Previsão de retorno: 15/02/2027");

        assertThat(DisponibilidadeLaboratorioCalculator.formatarMensagemIndisponibilidade(
                EstadoOperacionalLaboratorio.INTERDITADO, null))
                .contains("Previsão de retorno: A definir");
    }
}
