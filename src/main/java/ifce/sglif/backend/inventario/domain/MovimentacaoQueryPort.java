package ifce.sglif.backend.inventario.domain;

import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.shared.domain.PageResult;
import java.util.Optional;

public interface MovimentacaoQueryPort {

    PageResult<MovimentacaoView> listarPaginado(
            StatusChamado statusChamado,
            Long idLabOrigem,
            Long idLabDestino,
            Long idEquipamento,
            int page,
            int size);

    Optional<MovimentacaoView> buscarPorChamadoId(Long idChamado);
}
