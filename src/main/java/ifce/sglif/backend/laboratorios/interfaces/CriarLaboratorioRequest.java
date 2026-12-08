package ifce.sglif.backend.laboratorios.interfaces;

import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CriarLaboratorioRequest(
        @NotBlank(message = "Nome de identificação é obrigatório.")
        @Size(min = 2, max = 80, message = "Nome de identificação deve ter entre 2 e 80 caracteres.")
        String nomeIdentificacao,

        @NotBlank(message = "Bloco é obrigatório.")
        @Size(max = 20, message = "Bloco deve ter no máximo 20 caracteres.")
        String bloco,

        @NotBlank(message = "Sala é obrigatória.")
        @Size(max = 20, message = "Sala deve ter no máximo 20 caracteres.")
        String sala,

        @Size(max = 80, message = "Curso deve ter no máximo 80 caracteres.")
        String curso,

        @Min(value = 0, message = "Capacidade de alunos não pode ser negativa.")
        Integer capacidadeAlunos,

        StatusLaboratorio statusLaboratorio,

        LocalDate previsaoRetorno) {
}
