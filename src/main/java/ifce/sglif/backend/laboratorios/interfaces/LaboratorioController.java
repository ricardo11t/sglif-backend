package ifce.sglif.backend.laboratorios.interfaces;

import ifce.sglif.backend.laboratorios.application.AlterarStatusLaboratorioUseCase;
import ifce.sglif.backend.laboratorios.application.AtualizarLaboratorioUseCase;
import ifce.sglif.backend.laboratorios.application.BuscarLaboratorioUseCase;
import ifce.sglif.backend.laboratorios.application.CriarLaboratorioUseCase;
import ifce.sglif.backend.laboratorios.application.ListarLaboratoriosUseCase;
import ifce.sglif.backend.laboratorios.application.ListarVinculosLaboratorioUseCase;
import ifce.sglif.backend.laboratorios.application.RevogarVinculoDocenteUseCase;
import ifce.sglif.backend.laboratorios.application.VincularDocenteUseCase;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.shared.interfaces.PageResponse;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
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
@RequestMapping("/api/v1/laboratorios")
public class LaboratorioController {

    private final ListarLaboratoriosUseCase listarLaboratoriosUseCase;
    private final BuscarLaboratorioUseCase buscarLaboratorioUseCase;
    private final CriarLaboratorioUseCase criarLaboratorioUseCase;
    private final AtualizarLaboratorioUseCase atualizarLaboratorioUseCase;
    private final AlterarStatusLaboratorioUseCase alterarStatusLaboratorioUseCase;
    private final ListarVinculosLaboratorioUseCase listarVinculosLaboratorioUseCase;
    private final VincularDocenteUseCase vincularDocenteUseCase;
    private final RevogarVinculoDocenteUseCase revogarVinculoDocenteUseCase;

    public LaboratorioController(
            ListarLaboratoriosUseCase listarLaboratoriosUseCase,
            BuscarLaboratorioUseCase buscarLaboratorioUseCase,
            CriarLaboratorioUseCase criarLaboratorioUseCase,
            AtualizarLaboratorioUseCase atualizarLaboratorioUseCase,
            AlterarStatusLaboratorioUseCase alterarStatusLaboratorioUseCase,
            ListarVinculosLaboratorioUseCase listarVinculosLaboratorioUseCase,
            VincularDocenteUseCase vincularDocenteUseCase,
            RevogarVinculoDocenteUseCase revogarVinculoDocenteUseCase) {
        this.listarLaboratoriosUseCase = listarLaboratoriosUseCase;
        this.buscarLaboratorioUseCase = buscarLaboratorioUseCase;
        this.criarLaboratorioUseCase = criarLaboratorioUseCase;
        this.atualizarLaboratorioUseCase = atualizarLaboratorioUseCase;
        this.alterarStatusLaboratorioUseCase = alterarStatusLaboratorioUseCase;
        this.listarVinculosLaboratorioUseCase = listarVinculosLaboratorioUseCase;
        this.vincularDocenteUseCase = vincularDocenteUseCase;
        this.revogarVinculoDocenteUseCase = revogarVinculoDocenteUseCase;
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public PageResponse<LaboratorioResponse> listar(
            @RequestParam(required = false) String bloco,
            @RequestParam(required = false) String curso,
            @RequestParam(required = false) StatusLaboratorio status,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = listarLaboratoriosUseCase.executar(bloco, curso, status, busca, page, size);
        return new PageResponse<>(
                result.content().stream().map(LaboratorioResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'DOCENTE', 'TECNICO')")
    public LaboratorioResponse buscarPorId(@PathVariable Long id) {
        return LaboratorioResponse.from(buscarLaboratorioUseCase.executar(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<LaboratorioResponse> criar(@Valid @RequestBody CriarLaboratorioRequest request) {
        var result = criarLaboratorioUseCase.executar(new CriarLaboratorioUseCase.Command(
                request.nomeIdentificacao(),
                request.bloco(),
                request.sala(),
                request.curso(),
                request.capacidadeAlunos(),
                request.statusLaboratorio(),
                request.previsaoRetorno()));
        LaboratorioResponse body = LaboratorioResponse.from(result.laboratorio());
        return ResponseEntity.created(URI.create("/api/v1/laboratorios/" + body.id())).body(body);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public LaboratorioResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody AtualizarLaboratorioRequest request) {
        var result = atualizarLaboratorioUseCase.executar(id, new AtualizarLaboratorioUseCase.Command(
                request.nomeIdentificacao(),
                request.bloco(),
                request.sala(),
                request.curso(),
                request.capacidadeAlunos()));
        return LaboratorioResponse.from(result.laboratorio());
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public LaboratorioResponse alterarStatus(
            @PathVariable Long id,
            @Valid @RequestBody AlterarStatusLaboratorioRequest request) {
        var result = alterarStatusLaboratorioUseCase.executar(
                id,
                request.statusLaboratorio(),
                request.previsaoRetorno());
        return LaboratorioResponse.from(result.laboratorio());
    }

    @GetMapping("/{id}/vinculos")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'DOCENTE', 'TECNICO')")
    public List<VinculoDocenteResponse> listarVinculos(
            @PathVariable Long id,
            @RequestParam(defaultValue = "true") boolean somenteAtivos) {
        return listarVinculosLaboratorioUseCase.executar(id, somenteAtivos).stream()
                .map(VinculoDocenteResponse::from)
                .toList();
    }

    @PostMapping("/{id}/vinculos")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<VinculoDocenteResponse> vincularDocente(
            @PathVariable Long id,
            @Valid @RequestBody VincularDocenteRequest request) {
        var result = vincularDocenteUseCase.executar(id, new VincularDocenteUseCase.Command(
                request.idDocente(),
                request.tipoVinculo(),
                request.dataInicioAcesso(),
                request.dataFimAcesso()));
        VinculoDocenteResponse body = VinculoDocenteResponse.from(result.vinculo());
        return ResponseEntity.created(URI.create("/api/v1/laboratorios/" + id + "/vinculos/" + body.id()))
                .body(body);
    }

    @PatchMapping("/{id}/vinculos/{idVinculo}/revogar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public ResponseEntity<Void> revogarVinculo(
            @PathVariable Long id,
            @PathVariable Long idVinculo) {
        revogarVinculoDocenteUseCase.executar(id, idVinculo);
        return ResponseEntity.noContent().build();
    }
}
