package ifce.sglif.backend.checklists.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class ChecklistAfericaoTest {

    private static final Instant AGORA = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void deveRejeitarListaVaziaEDuplicidadeDeEquipamento() {
        assertThatThrownBy(() -> ChecklistAfericao.criar(1L, 10L, AGORA, null, List.of()))
                .isInstanceOf(BusinessRuleException.class);

        ChecklistItem item1 = ChecklistItem.criar(100L, StatusItemChecklist.OPERACIONAL, null);
        ChecklistItem itemDup = ChecklistItem.criar(100L, StatusItemChecklist.COM_DEFEITO, "Sem imagem");

        assertThatThrownBy(() -> ChecklistAfericao.criar(1L, 10L, AGORA, null, List.of(item1, itemDup)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deveContarFalhasEGerarMensagemLiteralUc05E1() {
        ChecklistAfericao checklist = ChecklistAfericao.criar(
                1L,
                10L,
                AGORA,
                "Vistoria da manhã",
                List.of(
                        ChecklistItem.criar(100L, StatusItemChecklist.OPERACIONAL, null),
                        ChecklistItem.criar(101L, StatusItemChecklist.COM_DEFEITO, "Fonte queimada"),
                        ChecklistItem.criar(102L, StatusItemChecklist.COM_DEFEITO, "Teclado falhando"),
                        ChecklistItem.criar(103L, StatusItemChecklist.AUSENTE, "Emprestado para coordenação")));

        assertThat(checklist.contarOperacionais()).isEqualTo(1);
        assertThat(checklist.contarDefeitos()).isEqualTo(2);
        assertThat(checklist.contarAusentes()).isEqualTo(1);
        assertThat(checklist.gerarMensagemPopUpFalhas()).isEqualTo(
                "Identificamos falhas em 2 equipamento(s). Deseja gerar chamados de manutenção automaticamente para estes itens?");

        ChecklistAfericao semFalhas = ChecklistAfericao.criar(
                1L,
                10L,
                AGORA,
                null,
                List.of(ChecklistItem.criar(100L, StatusItemChecklist.OPERACIONAL, null)));
        assertThat(semFalhas.gerarMensagemPopUpFalhas()).isNull();
    }
}
