package ifce.sglif.backend.portalpublico.application;

import ifce.sglif.backend.portalpublico.domain.EstadoOperacionalLaboratorio;
import ifce.sglif.backend.portalpublico.domain.LaboratorioPublicoDetalheView;
import ifce.sglif.backend.portalpublico.domain.LaboratorioPublicoResumoView;
import ifce.sglif.backend.portalpublico.domain.PortalPublicoFiltrosView;
import ifce.sglif.backend.portalpublico.domain.PortalPublicoQueryPort;
import ifce.sglif.backend.shared.domain.PageResult;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarPortalPublicoUseCase {

    private final PortalPublicoQueryPort queryPort;

    public ConsultarPortalPublicoUseCase(PortalPublicoQueryPort queryPort) {
        this.queryPort = queryPort;
    }

    @Transactional(readOnly = true)
    public PageResult<LaboratorioPublicoResumoView> listar(
            String bloco,
            String curso,
            EstadoOperacionalLaboratorio estadoOperacional,
            String busca,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.clamp(size, 1, 100);
        return queryPort.listarPublico(bloco, curso, estadoOperacional, busca, safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public LaboratorioPublicoDetalheView buscarPorId(Long idLaboratorio) {
        return queryPort.buscarPublicoPorId(idLaboratorio)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "LABORATORIO_NOT_FOUND",
                        "Laboratório não encontrado."));
    }

    @Transactional(readOnly = true)
    public PortalPublicoFiltrosView listarFiltros() {
        return queryPort.listarFiltrosDisponiveis();
    }
}
