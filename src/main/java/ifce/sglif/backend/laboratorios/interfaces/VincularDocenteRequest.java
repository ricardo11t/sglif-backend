package ifce.sglif.backend.laboratorios.interfaces;

import ifce.sglif.backend.laboratorios.domain.TipoVinculo;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record VincularDocenteRequest(
        @NotNull(message = "ID do docente é obrigatório.")
        Long idDocente,

        @NotNull(message = "Tipo de vínculo é obrigatório.")
        TipoVinculo tipoVinculo,

        LocalDate dataInicioAcesso,

        LocalDate dataFimAcesso) {
}
