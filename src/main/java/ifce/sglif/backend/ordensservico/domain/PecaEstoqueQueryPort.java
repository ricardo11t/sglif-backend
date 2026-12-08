package ifce.sglif.backend.ordensservico.domain;

import ifce.sglif.backend.shared.domain.PageResult;
import java.util.Optional;

public interface PecaEstoqueQueryPort {

    PageResult<PecaEstoqueView> listarPaginado(
            String busca,
            String categoria,
            boolean incluirInativas,
            int page,
            int size);

    Optional<PecaEstoqueView> buscarPorId(Long idPeca);
}
