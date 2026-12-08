package ifce.sglif.backend.inventario.interfaces;

import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.inventario.application.MovimentacaoAtivoService;
import ifce.sglif.backend.shared.interfaces.PageResponse;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/movimentacoes")
public class MovimentacaoController {

    private final MovimentacaoAtivoService movimentacaoAtivoService;

    public MovimentacaoController(MovimentacaoAtivoService movimentacaoAtivoService) {
        this.movimentacaoAtivoService = movimentacaoAtivoService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public PageResponse<MovimentacaoResponse> listar(
            @RequestParam(required = false) StatusChamado statusChamado,
            @RequestParam(required = false) Long laboratorioOrigemId,
            @RequestParam(required = false) Long laboratorioDestinoId,
            @RequestParam(required = false) Long equipamentoId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = movimentacaoAtivoService.listarMovimentacoes(
                statusChamado, laboratorioOrigemId, laboratorioDestinoId, equipamentoId, page, size);
        return new PageResponse<>(
                result.content().stream().map(MovimentacaoResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public ResponseEntity<MovimentacaoResponse> solicitar(
            @Valid @RequestBody SolicitarMovimentacaoRequest request) {
        var result = movimentacaoAtivoService.solicitarMovimentacao(
                new MovimentacaoAtivoService.SolicitarCommand(
                        request.idEquipamento(),
                        request.idLaboratorioDestino(),
                        request.justificativa()));
        MovimentacaoResponse body = MovimentacaoResponse.from(result.movimentacao());
        return ResponseEntity.created(URI.create("/api/v1/movimentacoes/" + body.idChamado())).body(body);
    }

    @PostMapping("/{chamadoId}/confirmar-recebimento")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public MovimentacaoResponse confirmarRecebimento(@PathVariable Long chamadoId) {
        var result = movimentacaoAtivoService.confirmarRecebimento(chamadoId);
        return MovimentacaoResponse.from(result.movimentacao());
    }

    @PostMapping("/{chamadoId}/cancelar")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public MovimentacaoResponse cancelar(
            @PathVariable Long chamadoId,
            @Valid @RequestBody CancelarMovimentacaoRequest request) {
        var result = movimentacaoAtivoService.cancelarMovimentacao(chamadoId, request.motivoCancelamento());
        return MovimentacaoResponse.from(result.movimentacao());
    }
}
