package ifce.sglif.backend.chamados.interfaces;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CancelarChamadoRequest(
        @NotBlank(message = "Motivo do cancelamento é obrigatório.")
                @Size(max = 2000, message = "Motivo do cancelamento deve ter no máximo 2000 caracteres.")
                String motivoCancelamento) {
}
