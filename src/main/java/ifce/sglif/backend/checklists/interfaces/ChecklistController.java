package ifce.sglif.backend.checklists.interfaces;

import ifce.sglif.backend.checklists.application.ConsultarChecklistsUseCase;
import ifce.sglif.backend.checklists.application.GerarChamadosChecklistUseCase;
import ifce.sglif.backend.checklists.application.ListarItensAfericaoLaboratorioUseCase;
import ifce.sglif.backend.checklists.application.RegistrarChecklistUseCase;
import ifce.sglif.backend.shared.interfaces.PageResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import org.springframework.http.HttpStatus;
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
@RequestMapping("/api/v1/checklists")
public class ChecklistController {

    private final ListarItensAfericaoLaboratorioUseCase listarItensUseCase;
    private final RegistrarChecklistUseCase registrarChecklistUseCase;
    private final GerarChamadosChecklistUseCase gerarChamadosChecklistUseCase;
    private final ConsultarChecklistsUseCase consultarChecklistsUseCase;

    public ChecklistController(
            ListarItensAfericaoLaboratorioUseCase listarItensUseCase,
            RegistrarChecklistUseCase registrarChecklistUseCase,
            GerarChamadosChecklistUseCase gerarChamadosChecklistUseCase,
            ConsultarChecklistsUseCase consultarChecklistsUseCase) {
        this.listarItensUseCase = listarItensUseCase;
        this.registrarChecklistUseCase = registrarChecklistUseCase;
        this.gerarChamadosChecklistUseCase = gerarChamadosChecklistUseCase;
        this.consultarChecklistsUseCase = consultarChecklistsUseCase;
    }

    @GetMapping("/laboratorios/{labId}/itens-afericao")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public List<ItemAfericaoLaboratorioResponse> listarItensParaAfericao(@PathVariable Long labId) {
        return listarItensUseCase.executar(labId).stream()
                .map(ItemAfericaoLaboratorioResponse::from)
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public ResponseEntity<ChecklistRegistradoResponse> registrar(
            @Valid @RequestBody RegistrarChecklistRequest request) {
        List<RegistrarChecklistUseCase.ItemCommand> itens = request.itens().stream()
                .map(i -> new RegistrarChecklistUseCase.ItemCommand(
                        i.idEquipamento(),
                        i.statusAvaliado(),
                        i.observacaoTecnica()))
                .toList();
        var result = registrarChecklistUseCase.executar(new RegistrarChecklistUseCase.Command(
                request.idLaboratorio(),
                request.observacoesGerais(),
                itens));
        ChecklistRegistradoResponse body = ChecklistRegistradoResponse.from(result);
        return ResponseEntity.created(URI.create("/api/v1/checklists/" + body.checklist().id()))
                .body(body);
    }

    @PostMapping("/{checklistId}/gerar-chamados")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public ResponseEntity<GeracaoChamadosChecklistResponse> gerarChamados(
            @PathVariable Long checklistId,
            @RequestBody(required = false) @Valid GerarChamadosChecklistRequest request) {
        GerarChamadosChecklistUseCase.Command command = request == null
                ? new GerarChamadosChecklistUseCase.Command(null, null)
                : new GerarChamadosChecklistUseCase.Command(
                        request.categoriaProblema(),
                        request.equipamentoIds());
        var result = gerarChamadosChecklistUseCase.executar(checklistId, command);
        GeracaoChamadosChecklistResponse body = GeracaoChamadosChecklistResponse.from(result);
        HttpStatus status = body.chamadosCriados().isEmpty() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(body);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public PageResponse<ChecklistResumoResponse> listar(
            @RequestParam(required = false) Long laboratorioId,
            @RequestParam(required = false) Instant dataInicio,
            @RequestParam(required = false) Instant dataFim,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = consultarChecklistsUseCase.listar(laboratorioId, dataInicio, dataFim, page, size);
        return new PageResponse<>(
                result.content().stream().map(ChecklistResumoResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @GetMapping("/{checklistId}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE')")
    public ChecklistDetalheResponse buscarPorId(@PathVariable Long checklistId) {
        return ChecklistDetalheResponse.from(consultarChecklistsUseCase.buscarPorId(checklistId));
    }
}
