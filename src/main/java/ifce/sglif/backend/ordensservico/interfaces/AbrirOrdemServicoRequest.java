package ifce.sglif.backend.ordensservico.interfaces;

import jakarta.validation.constraints.NotNull;

public record AbrirOrdemServicoRequest(
        @NotNull(message = "O chamado é obrigatório.") Long idChamado,
        Long idTecnico) {
}
