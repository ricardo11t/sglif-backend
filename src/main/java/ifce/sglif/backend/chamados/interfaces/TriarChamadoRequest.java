package ifce.sglif.backend.chamados.interfaces;

import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.PrioridadeChamado;
import jakarta.validation.constraints.NotNull;

public record TriarChamadoRequest(
        @NotNull(message = "Categoria do problema é obrigatória.") CategoriaProblema categoriaProblema,
        @NotNull(message = "Prioridade é obrigatória.") PrioridadeChamado prioridade,
        @NotNull(message = "Técnico responsável é obrigatório.") Long idTecnicoAtribuido) {
}
