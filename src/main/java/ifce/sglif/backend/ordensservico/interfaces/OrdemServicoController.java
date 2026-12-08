package ifce.sglif.backend.ordensservico.interfaces;

import ifce.sglif.backend.ordensservico.application.AbrirOrdemServicoUseCase;
import ifce.sglif.backend.ordensservico.application.ConsultarOrdensServicoUseCase;
import ifce.sglif.backend.ordensservico.application.GerenciarOrdemServicoUseCase;
import ifce.sglif.backend.ordensservico.domain.StatusReparo;
import ifce.sglif.backend.shared.interfaces.PageResponse;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ordens-servico")
@PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
public class OrdemServicoController {

    private final ConsultarOrdensServicoUseCase consultarOrdensServicoUseCase;
    private final AbrirOrdemServicoUseCase abrirOrdemServicoUseCase;
    private final GerenciarOrdemServicoUseCase gerenciarOrdemServicoUseCase;

    public OrdemServicoController(
            ConsultarOrdensServicoUseCase consultarOrdensServicoUseCase,
            AbrirOrdemServicoUseCase abrirOrdemServicoUseCase,
            GerenciarOrdemServicoUseCase gerenciarOrdemServicoUseCase) {
        this.consultarOrdensServicoUseCase = consultarOrdensServicoUseCase;
        this.abrirOrdemServicoUseCase = abrirOrdemServicoUseCase;
        this.gerenciarOrdemServicoUseCase = gerenciarOrdemServicoUseCase;
    }

    @GetMapping
    public PageResponse<OrdemServicoResumoResponse> listar(
            @RequestParam(required = false) StatusReparo statusReparo,
            @RequestParam(required = false) Long tecnicoId,
            @RequestParam(required = false) Long laboratorioId,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = consultarOrdensServicoUseCase.listar(statusReparo, tecnicoId, laboratorioId, busca, page, size);
        return new PageResponse<>(
                result.content().stream().map(OrdemServicoResumoResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @GetMapping("/{id}")
    public OrdemServicoDetalheResponse buscarPorId(@PathVariable Long id) {
        return OrdemServicoDetalheResponse.from(consultarOrdensServicoUseCase.buscarPorId(id));
    }

    @PostMapping
    public ResponseEntity<OrdemServicoDetalheResponse> abrir(@Valid @RequestBody AbrirOrdemServicoRequest request) {
        var result = abrirOrdemServicoUseCase.executar(
                new AbrirOrdemServicoUseCase.Command(request.idChamado(), request.idTecnico()));
        OrdemServicoDetalheResponse body = OrdemServicoDetalheResponse.from(result.ordemServico());
        return ResponseEntity.created(URI.create("/api/v1/ordens-servico/" + body.id())).body(body);
    }

    @PatchMapping("/{id}/diagnostico")
    public OrdemServicoDetalheResponse registrarDiagnostico(
            @PathVariable Long id,
            @RequestBody(required = false) RegistrarDiagnosticoRequest request) {
        String diagnostico = request != null ? request.diagnosticoTecnico() : null;
        var result = gerenciarOrdemServicoUseCase.registrarDiagnostico(id, diagnostico);
        return OrdemServicoDetalheResponse.from(result.ordemServico());
    }

    @PostMapping("/{id}/pausar")
    public OrdemServicoDetalheResponse pausar(
            @PathVariable Long id,
            @Valid @RequestBody PausarOrdemServicoRequest request) {
        var result = gerenciarOrdemServicoUseCase.pausarPorFaltaDePeca(id, request.motivo());
        return OrdemServicoDetalheResponse.from(result.ordemServico());
    }

    @PostMapping("/{id}/retomar")
    public OrdemServicoDetalheResponse retomar(@PathVariable Long id) {
        var result = gerenciarOrdemServicoUseCase.retomarReparo(id);
        return OrdemServicoDetalheResponse.from(result.ordemServico());
    }

    @PostMapping("/{id}/baixas-peca")
    public ResponseEntity<OrdemServicoDetalheResponse> registrarBaixaPeca(
            @PathVariable Long id,
            @Valid @RequestBody RegistrarBaixaPecaRequest request) {
        var result = gerenciarOrdemServicoUseCase.registrarBaixaPeca(
                id,
                new GerenciarOrdemServicoUseCase.BaixaPecaCommand(
                        request.idPeca(),
                        request.descricaoPeca(),
                        request.quantidade()));
        return ResponseEntity.status(HttpStatus.CREATED).body(OrdemServicoDetalheResponse.from(result.ordemServico()));
    }

    @PostMapping("/{id}/encerrar")
    public OrdemServicoDetalheResponse encerrar(
            @PathVariable Long id,
            @RequestBody(required = false) EncerrarOrdemServicoRequest request) {
        String diagnosticoOpcional = request != null ? request.diagnosticoTecnico() : null;
        var result = gerenciarOrdemServicoUseCase.encerrarOrdemServico(id, diagnosticoOpcional);
        return OrdemServicoDetalheResponse.from(result.ordemServico());
    }
}
