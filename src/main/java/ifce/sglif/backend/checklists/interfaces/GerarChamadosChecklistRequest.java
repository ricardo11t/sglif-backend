package ifce.sglif.backend.checklists.interfaces;

import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import java.util.List;

public record GerarChamadosChecklistRequest(
        CategoriaProblema categoriaProblema,
        List<Long> equipamentoIds) {
}
