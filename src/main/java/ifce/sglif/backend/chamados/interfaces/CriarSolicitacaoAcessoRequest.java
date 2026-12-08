package ifce.sglif.backend.chamados.interfaces;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;

public record CriarSolicitacaoAcessoRequest(
        @NotNull(message = "Laboratório é obrigatório.") Long idLaboratorio,
        LocalDate periodoAcessoInicio,
        LocalDate periodoAcessoFim,
        @NotBlank(message = "Justificativa é obrigatória.")
                @Size(max = 2000, message = "Justificativa deve ter no máximo 2000 caracteres.")
                String justificativa) {
}
