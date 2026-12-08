package ifce.sglif.backend.usuarios.interfaces;

import ifce.sglif.backend.usuarios.domain.StatusConta;
import jakarta.validation.constraints.NotNull;

public record AlterarStatusUsuarioRequest(
        @NotNull(message = "Status da conta é obrigatório.")
        StatusConta statusConta) {
}
