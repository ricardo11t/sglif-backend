package ifce.sglif.backend.portalpublico.interfaces;

import ifce.sglif.backend.portalpublico.application.ConsultarPortalPublicoUseCase;
import ifce.sglif.backend.portalpublico.domain.EstadoOperacionalLaboratorio;
import ifce.sglif.backend.shared.interfaces.PageResponse;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/public/laboratorios")
public class PortalPublicoController {

    private final ConsultarPortalPublicoUseCase consultarUseCase;

    public PortalPublicoController(ConsultarPortalPublicoUseCase consultarUseCase) {
        this.consultarUseCase = consultarUseCase;
    }

    @GetMapping
    public PageResponse<LaboratorioPublicoResumoResponse> listar(
            @RequestParam(required = false) String bloco,
            @RequestParam(required = false) String curso,
            @RequestParam(required = false) EstadoOperacionalLaboratorio estadoOperacional,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        var result = consultarUseCase.listar(bloco, curso, estadoOperacional, busca, page, size);
        return new PageResponse<>(
                result.content().stream().map(LaboratorioPublicoResumoResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @GetMapping("/filtros")
    public PortalPublicoFiltrosResponse listarFiltros() {
        return PortalPublicoFiltrosResponse.from(consultarUseCase.listarFiltros());
    }

    @GetMapping("/{id:\\d+}")
    public LaboratorioPublicoDetalheResponse buscarPorId(@PathVariable Long id) {
        return LaboratorioPublicoDetalheResponse.from(consultarUseCase.buscarPorId(id));
    }
}
