package ifce.sglif.backend.chamados.interfaces;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record MensagemInteracaoRequest(
        @NotBlank(message = "Mensagem é obrigatória.")
                @Size(max = 2000, message = "Mensagem deve ter no máximo 2000 caracteres.")
                String mensagem) {
}
