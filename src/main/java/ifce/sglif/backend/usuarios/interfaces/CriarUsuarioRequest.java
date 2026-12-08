package ifce.sglif.backend.usuarios.interfaces;

import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CriarUsuarioRequest(
        @NotBlank(message = "Nome completo é obrigatório.")
        @Size(min = 2, max = 100, message = "Nome completo deve ter entre 2 e 100 caracteres.")
        String nomeCompleto,

        @NotBlank(message = "Matrícula ou SIAPE é obrigatório.")
        @Size(min = 3, max = 20, message = "Matrícula ou SIAPE deve ter entre 3 e 20 caracteres.")
        String matriculaSiape,

        @NotBlank(message = "E-mail institucional é obrigatório.")
        @Email(message = "E-mail institucional inválido.")
        @Size(max = 100)
        String emailInstitucional,

        @NotNull(message = "Perfil de acesso é obrigatório.")
        PerfilAcesso perfilAcesso,

        @NotBlank(message = "Senha é obrigatória.")
        @Size(min = 8, max = 100, message = "Senha deve ter no mínimo 8 caracteres.")
        String senha) {
}
