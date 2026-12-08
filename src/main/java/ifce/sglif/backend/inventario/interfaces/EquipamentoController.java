package ifce.sglif.backend.inventario.interfaces;

import ifce.sglif.backend.inventario.application.AtualizarEquipamentoUseCase;
import ifce.sglif.backend.inventario.application.CadastrarEquipamentoUseCase;
import ifce.sglif.backend.inventario.application.ConsultarInventarioUseCase;
import ifce.sglif.backend.inventario.application.InativarEquipamentoUseCase;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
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
@RequestMapping("/api/v1/equipamentos")
public class EquipamentoController {

    private final ConsultarInventarioUseCase consultarInventarioUseCase;
    private final CadastrarEquipamentoUseCase cadastrarEquipamentoUseCase;
    private final AtualizarEquipamentoUseCase atualizarEquipamentoUseCase;
    private final InativarEquipamentoUseCase inativarEquipamentoUseCase;

    public EquipamentoController(
            ConsultarInventarioUseCase consultarInventarioUseCase,
            CadastrarEquipamentoUseCase cadastrarEquipamentoUseCase,
            AtualizarEquipamentoUseCase atualizarEquipamentoUseCase,
            InativarEquipamentoUseCase inativarEquipamentoUseCase) {
        this.consultarInventarioUseCase = consultarInventarioUseCase;
        this.cadastrarEquipamentoUseCase = cadastrarEquipamentoUseCase;
        this.atualizarEquipamentoUseCase = atualizarEquipamentoUseCase;
        this.inativarEquipamentoUseCase = inativarEquipamentoUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public PageResponse<EquipamentoResponse> listar(
            @RequestParam(required = false) Long laboratorioId,
            @RequestParam(required = false) StatusOperacionalEquipamento statusOperacional,
            @RequestParam(required = false) String categoria,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "false") boolean incluirInativos,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = consultarInventarioUseCase.listar(
                laboratorioId, statusOperacional, categoria, busca, incluirInativos, page, size);
        return new PageResponse<>(
                result.content().stream().map(EquipamentoResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public EquipamentoResponse buscarPorId(@PathVariable Long id) {
        return EquipamentoResponse.from(consultarInventarioUseCase.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public ResponseEntity<EquipamentoResponse> cadastrar(
            @Valid @RequestBody CadastrarEquipamentoRequest request) {
        var result = cadastrarEquipamentoUseCase.executar(new CadastrarEquipamentoUseCase.Command(
                request.idLaboratorio(),
                request.numeroPatrimonio(),
                request.categoria(),
                request.fabricanteModelo()));
        EquipamentoResponse body = EquipamentoResponse.from(result.equipamento());
        return ResponseEntity.created(URI.create("/api/v1/equipamentos/" + body.id())).body(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public EquipamentoResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarEquipamentoRequest request) {
        var result = atualizarEquipamentoUseCase.executar(
                id,
                new AtualizarEquipamentoUseCase.Command(
                        request.numeroPatrimonio(),
                        request.categoria(),
                        request.fabricanteModelo()));
        return EquipamentoResponse.from(result.equipamento());
    }

    @PatchMapping("/{id}/inativar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public EquipamentoResponse inativar(@PathVariable Long id) {
        var result = inativarEquipamentoUseCase.executar(id);
        return EquipamentoResponse.from(result.equipamento());
    }
}
