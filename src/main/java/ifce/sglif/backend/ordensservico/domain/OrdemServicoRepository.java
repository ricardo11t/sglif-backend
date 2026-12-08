package ifce.sglif.backend.ordensservico.domain;

import java.util.Optional;

public interface OrdemServicoRepository {

    OrdemServico salvar(OrdemServico ordemServico);

    Optional<OrdemServico> buscarPorId(Long idOs);

    Optional<OrdemServico> buscarPorChamadoId(Long idChamado);

    boolean existePorChamadoId(Long idChamado);

    OrdemServicoPausa salvarPausa(OrdemServicoPausa pausa);

    Optional<OrdemServicoPausa> buscarPausaEmAbertoPorOs(Long idOs);
}
