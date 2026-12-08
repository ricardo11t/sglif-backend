package ifce.sglif.backend.checklists.interfaces;

import ifce.sglif.backend.checklists.domain.StatusItemChecklist;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

public record RegistrarChecklistRequest(
        @NotNull(message = "Laboratório é obrigatório.") Long idLaboratorio,
        @Size(max = 2000, message = "Observações gerais devem ter no máximo 2000 caracteres.")
                String observacoesGerais,
        @NotEmpty(message = "É obrigatório avaliar ao menos um equipamento.")
                List<@Valid ItemRequest> itens) {

    public record ItemRequest(
            @NotNull(message = "Equipamento é obrigatório.") Long idEquipamento,
            @NotNull(message = "Status avaliado é obrigatório.") StatusItemChecklist statusAvaliado,
            @Size(max = 255, message = "Observação técnica deve ter no máximo 255 caracteres.")
                    String observacaoTecnica) {
    }
}
