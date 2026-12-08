package ifce.sglif.backend.ordensservico.interfaces;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record RegistrarBaixaPecaRequest(
        Long idPeca,
        @Size(max = 100, message = "Descrição da peça deve ter no máximo 100 caracteres.") String descricaoPeca,
        @NotNull(message = "A quantidade é obrigatória.")
                @Min(value = 1, message = "A quantidade deve ser no mínimo 1.")
                Integer quantidade) {
}
