package ifce.sglif.backend.inventario.interfaces;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record SolicitarMovimentacaoRequest(
        @NotNull(message = "Equipamento é obrigatório.") Long idEquipamento,
        @NotNull(message = "Laboratório de destino é obrigatório.") Long idLaboratorioDestino,
        @NotBlank(message = "Justificativa da movimentação é obrigatória.")
                @Size(max = 2000, message = "Justificativa deve ter no máximo 2000 caracteres.")
                String justificativa) {
}
