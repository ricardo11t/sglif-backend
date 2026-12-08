package ifce.sglif.backend.auth.interfaces;

import jakarta.validation.constraints.NotBlank;

public record LoginRequest(
        @NotBlank(message = "Login (e-mail ou matrícula) é obrigatório.")
        String login,

        @NotBlank(message = "Senha é obrigatória.")
        String senha) {
}
