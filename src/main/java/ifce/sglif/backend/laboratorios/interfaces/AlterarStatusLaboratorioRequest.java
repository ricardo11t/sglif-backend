package ifce.sglif.backend.laboratorios.interfaces;

import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record AlterarStatusLaboratorioRequest(
        @NotNull(message = "Status do laboratório é obrigatório.")
        StatusLaboratorio statusLaboratorio,

        LocalDate previsaoRetorno) {
}
