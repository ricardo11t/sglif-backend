package ifce.sglif.backend.checklists.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.util.Objects;

public class ChecklistItem {

    private final Long id;
    private final Long idEquipamento;
    private final StatusItemChecklist statusAvaliado;
    private final String observacaoTecnica;

    private ChecklistItem(
            Long id,
            Long idEquipamento,
            StatusItemChecklist statusAvaliado,
            String observacaoTecnica) {
        this.id = id;
        this.idEquipamento = Objects.requireNonNull(idEquipamento, "idEquipamento obrigatório");
        this.statusAvaliado = Objects.requireNonNull(statusAvaliado, "statusAvaliado obrigatório");
        this.observacaoTecnica = validateObservacao(observacaoTecnica);
    }

    public static ChecklistItem criar(
            Long idEquipamento,
            StatusItemChecklist statusAvaliado,
            String observacaoTecnica) {
        return new ChecklistItem(null, idEquipamento, statusAvaliado, observacaoTecnica);
    }

    public static ChecklistItem reconstituir(
            Long id,
            Long idEquipamento,
            StatusItemChecklist statusAvaliado,
            String observacaoTecnica) {
        return new ChecklistItem(id, idEquipamento, statusAvaliado, observacaoTecnica);
    }

    private static String validateObservacao(String raw) {
        if (raw == null) {
            return null;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return null;
        }
        if (trimmed.length() > 255) {
            throw new BusinessRuleException(
                    "OBSERVACAO_TECNICA_EXCEDIDA",
                    "Observação técnica deve ter no máximo 255 caracteres.");
        }
        return trimmed;
    }

    public Long getId() {
        return id;
    }

    public Long getIdEquipamento() {
        return idEquipamento;
    }

    public StatusItemChecklist getStatusAvaliado() {
        return statusAvaliado;
    }

    public String getObservacaoTecnica() {
        return observacaoTecnica;
    }
}
