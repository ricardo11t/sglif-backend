package ifce.sglif.backend.checklists.domain;

import ifce.sglif.backend.shared.domain.PageResult;
import java.time.Instant;
import java.util.Optional;

public interface ChecklistRepository {

    ChecklistAfericao salvar(ChecklistAfericao checklist);

    Optional<ChecklistAfericao> buscarPorId(Long id);

    PageResult<ChecklistResumoView> listarPaginado(
            Long idLaboratorio,
            Instant dataInicio,
            Instant dataFim,
            int page,
            int size);

    Optional<ChecklistDetalheView> buscarDetalhePorId(Long id);
}
