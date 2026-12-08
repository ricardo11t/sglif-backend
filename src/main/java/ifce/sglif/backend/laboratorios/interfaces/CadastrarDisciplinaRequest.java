package ifce.sglif.backend.laboratorios.interfaces;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CadastrarDisciplinaRequest(
        @NotBlank(message = "Código da disciplina é obrigatório.")
        @Size(max = 20, message = "Código da disciplina deve ter no máximo 20 caracteres.")
        String codigo,

        @NotBlank(message = "Nome da disciplina é obrigatório.")
        @Size(max = 120, message = "Nome da disciplina deve ter no máximo 120 caracteres.")
        String nome,

        @NotBlank(message = "Período letivo é obrigatório.")
        @Size(max = 15, message = "Período letivo deve ter no máximo 15 caracteres.")
        String periodoLetivo,

        @NotNull(message = "ID do docente é obrigatório.")
        Long idDocente,

        @NotNull(message = "ID do laboratório é obrigatório.")
        Long idLaboratorio) {
}
