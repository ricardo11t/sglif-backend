package ifce.sglif.backend.ordensservico.interfaces;

import jakarta.validation.constraints.Min;

public record EntradaEstoqueRequest(
        @Min(value = 1, message = "Quantidade de entrada deve ser no mínimo 1.") int quantidade) {
}
