package ifce.sglif.backend.ordensservico.interfaces;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CriarPecaEstoqueRequest(
        @NotBlank(message = "Código SKU é obrigatório.")
                @Size(max = 40, message = "Código SKU deve ter no máximo 40 caracteres.")
                String codigoSku,
        @NotBlank(message = "Nome/descrição da peça é obrigatório.")
                @Size(max = 100, message = "Nome/descrição deve ter no máximo 100 caracteres.")
                String nomeDescricao,
        @NotBlank(message = "Categoria é obrigatória.")
                @Size(max = 50, message = "Categoria deve ter no máximo 50 caracteres.")
                String categoria,
        @Min(value = 0, message = "Quantidade disponível não pode ser negativa.") int quantidadeDisponivel,
        @Min(value = 0, message = "Estoque mínimo não pode ser negativo.") int estoqueMinimo) {
}
