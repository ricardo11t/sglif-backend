package ifce.sglif.backend.portalpublico.domain;

import ifce.sglif.backend.shared.domain.PageResult;
import java.util.Optional;

public interface PortalPublicoQueryPort {

    PageResult<LaboratorioPublicoResumoView> listarPublico(
            String bloco,
            String curso,
            EstadoOperacionalLaboratorio estadoOperacional,
            String busca,
            int page,
            int size);

    Optional<LaboratorioPublicoDetalheView> buscarPublicoPorId(Long idLaboratorio);

    PortalPublicoFiltrosView listarFiltrosDisponiveis();
}
