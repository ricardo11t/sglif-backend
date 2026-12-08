package ifce.sglif.backend.ordensservico.interfaces;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PausarOrdemServicoRequest(
        @NotBlank(message = "O motivo da pausa é obrigatório.")
                @Size(max = 255, message = "O motivo da pausa deve ter no máximo 255 caracteres.")
                String motivo) {
}
