package ifce.sglif.backend.laboratorios.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class LaboratorioTest {

    private static final Instant T0 = Instant.parse("2026-12-07T10:00:00Z");
    private static final Instant T1 = Instant.parse("2026-12-07T11:00:00Z");
    private static final Instant T2 = Instant.parse("2026-12-07T12:00:00Z");

    @Test
    void criarEExecutarMaquinaEstadosDe05() {
        Laboratorio lab = Laboratorio.criar(
                "  Lab   de Redes  ",
                " Bloco A ",
                " Sala 101 ",
                " Ciência da Computação ",
                40,
                null,
                null,
                T0);

        assertThat(lab.estaAtivo()).isTrue();
        assertThat(lab.getStatusLaboratorio()).isEqualTo(StatusLaboratorio.ATIVO);
        assertThat(lab.getNomeIdentificacao()).isEqualTo("Lab de Redes");
        assertThat(lab.getBloco()).isEqualTo("Bloco A");
        assertThat(lab.getSala()).isEqualTo("Sala 101");
        assertThat(lab.getExcluidoEm()).isNull();
        assertThat(lab.getPrevisaoRetorno()).isNull();

        LocalDate retorno = LocalDate.of(2027, 2, 10);
        lab.inativar(retorno, T1);
        assertThat(lab.estaAtivo()).isFalse();
        assertThat(lab.getStatusLaboratorio()).isEqualTo(StatusLaboratorio.INATIVO);
        assertThat(lab.getPrevisaoRetorno()).isEqualTo(retorno);
        assertThat(lab.getExcluidoEm()).isEqualTo(T1);

        lab.ativar(T2);
        assertThat(lab.estaAtivo()).isTrue();
        assertThat(lab.getStatusLaboratorio()).isEqualTo(StatusLaboratorio.ATIVO);
        assertThat(lab.getPrevisaoRetorno()).isNull();
        assertThat(lab.getExcluidoEm()).isNull();
        assertThat(lab.getAtualizadoEm()).isEqualTo(T2);
    }

    @Test
    void rejeitaCamposObrigatoriosInvalidosECapacidadeNegativa() {
        assertThatThrownBy(() -> Laboratorio.criar("A", "B1", "S1", null, 10, null, null, T0))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code")
                .isEqualTo("INVALID_LAB_NAME");

        assertThatThrownBy(() -> Laboratorio.criar("Lab OK", " ", "S1", null, 10, null, null, T0))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code")
                .isEqualTo("INVALID_LAB_BLOCO");

        assertThatThrownBy(() -> Laboratorio.criar("Lab OK", "B1", "", null, 10, null, null, T0))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code")
                .isEqualTo("INVALID_LAB_SALA");

        assertThatThrownBy(() -> Laboratorio.criar("Lab OK", "B1", "S1", null, -1, null, null, T0))
                .isInstanceOf(BusinessRuleException.class)
                .extracting("code")
                .isEqualTo("INVALID_LAB_CAPACIDADE");
    }
}
