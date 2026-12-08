package ifce.sglif.backend.checklists.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Rich domain aggregate representing a functional inspection checklist (UC05 / RF-12).
 */
public class ChecklistAfericao {

    private final Long id;
    private final Long idLaboratorio;
    private final Long idResponsavel;
    private final Instant dataHoraChecklist;
    private final String observacoesGerais;
    private final List<ChecklistItem> itens;

    private ChecklistAfericao(
            Long id,
            Long idLaboratorio,
            Long idResponsavel,
            Instant dataHoraChecklist,
            String observacoesGerais,
            List<ChecklistItem> itens) {
        this.id = id;
        this.idLaboratorio = Objects.requireNonNull(idLaboratorio, "idLaboratorio obrigatório");
        this.idResponsavel = Objects.requireNonNull(idResponsavel, "idResponsavel obrigatório");
        this.dataHoraChecklist = Objects.requireNonNull(dataHoraChecklist, "dataHoraChecklist obrigatório");
        this.observacoesGerais = normalizeNullable(observacoesGerais);
        if (itens == null || itens.isEmpty()) {
            throw new BusinessRuleException(
                    "CHECKLIST_ITENS_OBRIGATORIOS",
                    "O checklist deve conter ao menos um equipamento avaliado.");
        }
        Set<Long> seenEquipamentos = new HashSet<>();
        for (ChecklistItem item : itens) {
            Objects.requireNonNull(item, "item obrigatório");
            if (!seenEquipamentos.add(item.getIdEquipamento())) {
                throw new BusinessRuleException(
                        "CHECKLIST_EQUIPAMENTO_DUPLICADO",
                        "Não é permitido avaliar o mesmo equipamento mais de uma vez no checklist.");
            }
        }
        this.itens = List.copyOf(itens);
    }

    public static ChecklistAfericao criar(
            Long idLaboratorio,
            Long idResponsavel,
            Instant dataHoraChecklist,
            String observacoesGerais,
            List<ChecklistItem> itens) {
        return new ChecklistAfericao(null, idLaboratorio, idResponsavel, dataHoraChecklist, observacoesGerais, itens);
    }

    public static ChecklistAfericao reconstituir(
            Long id,
            Long idLaboratorio,
            Long idResponsavel,
            Instant dataHoraChecklist,
            String observacoesGerais,
            List<ChecklistItem> itens) {
        return new ChecklistAfericao(id, idLaboratorio, idResponsavel, dataHoraChecklist, observacoesGerais, itens);
    }

    public List<ChecklistItem> itensComDefeito() {
        return itens.stream()
                .filter(i -> i.getStatusAvaliado() == StatusItemChecklist.COM_DEFEITO)
                .toList();
    }

    public int contarOperacionais() {
        return (int) itens.stream().filter(i -> i.getStatusAvaliado() == StatusItemChecklist.OPERACIONAL).count();
    }

    public int contarDefeitos() {
        return (int) itens.stream().filter(i -> i.getStatusAvaliado() == StatusItemChecklist.COM_DEFEITO).count();
    }

    public int contarAusentes() {
        return (int) itens.stream().filter(i -> i.getStatusAvaliado() == StatusItemChecklist.AUSENTE).count();
    }

    public String gerarMensagemPopUpFalhas() {
        int falhas = contarDefeitos();
        if (falhas == 0) {
            return null;
        }
        return "Identificamos falhas em " + falhas
                + " equipamento(s). Deseja gerar chamados de manutenção automaticamente para estes itens?";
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

    public Long getIdLaboratorio() {
        return idLaboratorio;
    }

    public Long getIdResponsavel() {
        return idResponsavel;
    }

    public Instant getDataHoraChecklist() {
        return dataHoraChecklist;
    }

    public String getObservacoesGerais() {
        return observacoesGerais;
    }

    public List<ChecklistItem> getItens() {
        return itens;
    }
}
