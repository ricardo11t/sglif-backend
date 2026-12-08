package ifce.sglif.backend.chamados.domain;

import ifce.sglif.backend.shared.domain.PageResult;
import java.util.Optional;

public interface SolicitacaoAcessoQueryPort {

    PageResult<SolicitacaoAcessoView> listarPaginado(
            StatusChamado statusChamado,
            Long idLaboratorio,
            Long somenteSolicitanteId,
            String busca,
            int page,
            int size);

    Optional<SolicitacaoAcessoView> buscarPorId(Long idChamado);
}
