package ifce.sglif.backend.chamados.interfaces;

import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AbrirChamadoRequest(
        @NotNull(message = "Laboratório de origem é obrigatório.") Long idLabOrigem,
        Long idEquipamento,
        Long idDocentePresente,
        @NotNull(message = "Categoria do problema é obrigatória.") CategoriaProblema categoriaProblema,
        @NotBlank(message = "Descrição do problema é obrigatória.")
                @Size(max = 2000, message = "Descrição deve ter no máximo 2000 caracteres.")
                String descricaoJustificativa) {
}
