package ifce.sglif.backend.ordensservico.domain;

import ifce.sglif.backend.shared.domain.PageResult;
import java.time.Instant;
import java.util.Optional;

public interface OrdemServicoQueryPort {

    PageResult<OrdemServicoResumoView> listarPaginado(
            StatusReparo statusReparo,
            Long idTecnico,
            Long idLaboratorio,
            String busca,
            Instant referenciaAgora,
            int page,
            int size);

    Optional<OrdemServicoDetalheView> buscarDetalhePorId(Long idOs, Instant referenciaAgora);
}
