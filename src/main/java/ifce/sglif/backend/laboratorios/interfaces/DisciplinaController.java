package ifce.sglif.backend.laboratorios.interfaces;

import ifce.sglif.backend.laboratorios.application.CadastrarDisciplinaUseCase;
import ifce.sglif.backend.laboratorios.application.EncerrarDisciplinaUseCase;
import ifce.sglif.backend.laboratorios.application.ListarDisciplinasUseCase;
import ifce.sglif.backend.shared.interfaces.PageResponse;
import jakarta.validation.Valid;
import java.net.URI;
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
@RequestMapping("/api/v1/disciplinas")
public class DisciplinaController {

    private final ListarDisciplinasUseCase listarDisciplinasUseCase;
    private final CadastrarDisciplinaUseCase cadastrarDisciplinaUseCase;
    private final EncerrarDisciplinaUseCase encerrarDisciplinaUseCase;

    public DisciplinaController(
            ListarDisciplinasUseCase listarDisciplinasUseCase,
            CadastrarDisciplinaUseCase cadastrarDisciplinaUseCase,
            EncerrarDisciplinaUseCase encerrarDisciplinaUseCase) {
        this.listarDisciplinasUseCase = listarDisciplinasUseCase;
        this.cadastrarDisciplinaUseCase = cadastrarDisciplinaUseCase;
        this.encerrarDisciplinaUseCase = encerrarDisciplinaUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'DOCENTE')")
    public PageResponse<DisciplinaResponse> listar(
            @RequestParam(required = false) Long idLaboratorio,
            @RequestParam(required = false) Long idDocente,
            @RequestParam(required = false) Boolean ativo,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = listarDisciplinasUseCase.executar(idLaboratorio, idDocente, ativo, busca, page, size);
        return new PageResponse<>(
                result.content().stream().map(DisciplinaResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<DisciplinaResponse> cadastrar(@Valid @RequestBody CadastrarDisciplinaRequest request) {
        var result = cadastrarDisciplinaUseCase.executar(new CadastrarDisciplinaUseCase.Command(
                request.codigo(),
                request.nome(),
                request.periodoLetivo(),
                request.idDocente(),
                request.idLaboratorio()));
        DisciplinaResponse body = DisciplinaResponse.from(result.disciplina());
        return ResponseEntity.created(URI.create("/api/v1/disciplinas/" + body.id())).body(body);
    }

    @PatchMapping("/{id}/encerrar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> encerrar(@PathVariable Long id) {
        encerrarDisciplinaUseCase.executar(id);
        return ResponseEntity.noContent().build();
    }
}
