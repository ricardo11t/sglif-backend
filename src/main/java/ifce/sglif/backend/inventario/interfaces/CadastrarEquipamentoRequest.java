package ifce.sglif.backend.inventario.interfaces;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CadastrarEquipamentoRequest(
        @NotNull(message = "Laboratório é obrigatório.") Long idLaboratorio,
        @Size(max = 50, message = "Número de patrimônio deve ter no máximo 50 caracteres.") String numeroPatrimonio,
        @NotBlank(message = "Categoria é obrigatória.")
                @Size(max = 40, message = "Categoria deve ter no máximo 40 caracteres.")
                String categoria,
        @Size(max = 100, message = "Fabricante/modelo deve ter no máximo 100 caracteres.") String fabricanteModelo) {
}
