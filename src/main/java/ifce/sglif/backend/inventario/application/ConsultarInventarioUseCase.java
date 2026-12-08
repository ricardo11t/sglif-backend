package ifce.sglif.backend.inventario.application;

import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.EquipamentoView;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
import ifce.sglif.backend.shared.domain.PageResult;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarInventarioUseCase {

    private final EquipamentoAtivoRepository equipamentoRepository;

    public ConsultarInventarioUseCase(EquipamentoAtivoRepository equipamentoRepository) {
        this.equipamentoRepository = equipamentoRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<EquipamentoView> listar(
            Long laboratorioId,
            StatusOperacionalEquipamento statusOperacional,
            String categoria,
            String busca,
            boolean incluirInativos,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.clamp(size, 1, 200);
        return equipamentoRepository.listarPaginado(
                laboratorioId,
                statusOperacional,
                categoria,
                busca,
                incluirInativos,
                safePage,
                safeSize);
    }

    @Transactional(readOnly = true)
    public EquipamentoView buscarPorId(Long id) {
        return equipamentoRepository.buscarDetalhePorId(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "EQUIPAMENTO_NOT_FOUND",
                        "Equipamento não encontrado."));
    }
}
