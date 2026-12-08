package ifce.sglif.backend.inventario.domain;

import ifce.sglif.backend.shared.domain.PageResult;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface EquipamentoAtivoRepository {

    EquipamentoAtivo salvar(EquipamentoAtivo equipamento);

    List<EquipamentoAtivo> salvarTodos(Collection<EquipamentoAtivo> equipamentos);

    Optional<EquipamentoAtivo> buscarPorId(Long id);

    List<EquipamentoAtivo> buscarTodosPorIds(Collection<Long> ids);

    boolean existePorNumeroPatrimonio(String numeroPatrimonio);

    boolean existePorNumeroPatrimonioOutroId(String numeroPatrimonio, Long idIgnorado);

    boolean possuiOrdemServicoAberta(Long idEquipamento);

    PageResult<EquipamentoView> listarPaginado(
            Long idLaboratorio,
            StatusOperacionalEquipamento statusOperacional,
            String categoria,
            String busca,
            boolean incluirInativos,
            int page,
            int size);

    Optional<EquipamentoView> buscarDetalhePorId(Long id);

    List<EquipamentoAtivo> listarAtivosNaoBaixadosPorLaboratorio(Long idLaboratorio);
}
