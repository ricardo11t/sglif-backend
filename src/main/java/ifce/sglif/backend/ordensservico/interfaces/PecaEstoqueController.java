package ifce.sglif.backend.ordensservico.interfaces;

import ifce.sglif.backend.ordensservico.application.GerenciarPecaEstoqueUseCase;
import ifce.sglif.backend.shared.interfaces.PageResponse;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/pecas-estoque")
public class PecaEstoqueController {

    private final GerenciarPecaEstoqueUseCase gerenciarPecaEstoqueUseCase;

    public PecaEstoqueController(GerenciarPecaEstoqueUseCase gerenciarPecaEstoqueUseCase) {
        this.gerenciarPecaEstoqueUseCase = gerenciarPecaEstoqueUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public PageResponse<PecaEstoqueResponse> listar(
            @RequestParam(required = false) String busca,
            @RequestParam(required = false) String categoria,
            @RequestParam(defaultValue = "false") boolean incluirInativas,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = gerenciarPecaEstoqueUseCase.listar(busca, categoria, incluirInativas, page, size);
        return new PageResponse<>(
                result.content().stream().map(PecaEstoqueResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public PecaEstoqueResponse buscarPorId(@PathVariable Long id) {
        return PecaEstoqueResponse.from(gerenciarPecaEstoqueUseCase.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public ResponseEntity<PecaEstoqueResponse> criar(@Valid @RequestBody CriarPecaEstoqueRequest request) {
        var result = gerenciarPecaEstoqueUseCase.criar(new GerenciarPecaEstoqueUseCase.CriarPecaCommand(
                request.codigoSku(),
                request.nomeDescricao(),
                request.categoria(),
                request.quantidadeDisponivel(),
                request.estoqueMinimo()));
        PecaEstoqueResponse body = PecaEstoqueResponse.from(result.peca());
        return ResponseEntity.created(URI.create("/api/v1/pecas-estoque/" + body.id())).body(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public PecaEstoqueResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarPecaEstoqueRequest request) {
        var result = gerenciarPecaEstoqueUseCase.atualizar(
                id,
                new GerenciarPecaEstoqueUseCase.AtualizarPecaCommand(
                        request.nomeDescricao(),
                        request.categoria(),
                        request.estoqueMinimo()));
        return PecaEstoqueResponse.from(result.peca());
    }

    @PatchMapping("/{id}/entrada")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public PecaEstoqueResponse registrarEntrada(
            @PathVariable Long id,
            @Valid @RequestBody EntradaEstoqueRequest request) {
        var result = gerenciarPecaEstoqueUseCase.registrarEntrada(id, request.quantidade());
        return PecaEstoqueResponse.from(result.peca());
    }

    @PatchMapping("/{id}/inativar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public PecaEstoqueResponse inativar(@PathVariable Long id) {
        var result = gerenciarPecaEstoqueUseCase.inativar(id);
        return PecaEstoqueResponse.from(result.peca());
    }
}
