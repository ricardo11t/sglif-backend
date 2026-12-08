package ifce.sglif.backend.checklists.application;

import ifce.sglif.backend.checklists.domain.ChecklistDetalheView;
import ifce.sglif.backend.checklists.domain.ChecklistRepository;
import ifce.sglif.backend.checklists.domain.ChecklistResumoView;
import ifce.sglif.backend.shared.domain.PageResult;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Instant;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarChecklistsUseCase {

    private final ChecklistRepository checklistRepository;

    public ConsultarChecklistsUseCase(ChecklistRepository checklistRepository) {
        this.checklistRepository = checklistRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<ChecklistResumoView> listar(
            Long laboratorioId,
            Instant dataInicio,
            Instant dataFim,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.clamp(size, 1, 100);
        return checklistRepository.listarPaginado(laboratorioId, dataInicio, dataFim, safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public ChecklistDetalheView buscarPorId(Long checklistId) {
        return checklistRepository.buscarDetalhePorId(checklistId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CHECKLIST_NOT_FOUND",
                        "Checklist de aferição não encontrado."));
    }
}
