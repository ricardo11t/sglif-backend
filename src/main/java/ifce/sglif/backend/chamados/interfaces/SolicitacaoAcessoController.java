package ifce.sglif.backend.chamados.interfaces;

import ifce.sglif.backend.chamados.application.ConsultarSolicitacoesAcessoUseCase;
import ifce.sglif.backend.chamados.application.DecidirSolicitacaoAcessoUseCase;
import ifce.sglif.backend.chamados.application.SolicitarAcessoLaboratorioUseCase;
import ifce.sglif.backend.chamados.domain.StatusChamado;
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
@RequestMapping("/api/v1/solicitacoes-acesso")
public class SolicitacaoAcessoController {

    private final ConsultarSolicitacoesAcessoUseCase consultarUseCase;
    private final SolicitarAcessoLaboratorioUseCase solicitarUseCase;
    private final DecidirSolicitacaoAcessoUseCase decidirUseCase;

    public SolicitacaoAcessoController(
            ConsultarSolicitacoesAcessoUseCase consultarUseCase,
            SolicitarAcessoLaboratorioUseCase solicitarUseCase,
            DecidirSolicitacaoAcessoUseCase decidirUseCase) {
        this.consultarUseCase = consultarUseCase;
        this.solicitarUseCase = solicitarUseCase;
        this.decidirUseCase = decidirUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'DOCENTE')")
    public PageResponse<SolicitacaoAcessoResponse> listar(
            @RequestParam(required = false) StatusChamado status,
            @RequestParam(required = false) Long laboratorioId,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = consultarUseCase.listar(status, laboratorioId, busca, page, size);
        return new PageResponse<>(
                result.content().stream().map(SolicitacaoAcessoResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'DOCENTE')")
    public SolicitacaoAcessoResponse buscarPorId(@PathVariable Long id) {
        return SolicitacaoAcessoResponse.from(consultarUseCase.buscarPorId(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('DOCENTE')")
    public ResponseEntity<SolicitacaoAcessoResponse> solicitar(
            @Valid @RequestBody CriarSolicitacaoAcessoRequest request) {
        var result = solicitarUseCase.executar(new SolicitarAcessoLaboratorioUseCase.Command(
                request.idLaboratorio(),
                request.periodoAcessoInicio(),
                request.periodoAcessoFim(),
                request.justificativa()));
        SolicitacaoAcessoResponse body = SolicitacaoAcessoResponse.from(result.solicitacao());
        return ResponseEntity.created(URI.create("/api/v1/solicitacoes-acesso/" + body.id())).body(body);
    }

    @PostMapping("/{id}/aprovar")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public SolicitacaoAcessoResponse aprovar(@PathVariable Long id) {
        return SolicitacaoAcessoResponse.from(decidirUseCase.aprovar(id).solicitacao());
    }

    @PostMapping("/{id}/indeferir")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public SolicitacaoAcessoResponse indeferir(
            @PathVariable Long id,
            @RequestBody(required = false) @Valid IndeferirSolicitacaoAcessoRequest request) {
        String motivo = request != null ? request.motivo() : null;
        return SolicitacaoAcessoResponse.from(decidirUseCase.indeferir(id, motivo).solicitacao());
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'DOCENTE')")
    public SolicitacaoAcessoResponse cancelar(
            @PathVariable Long id,
            @Valid @RequestBody CancelarSolicitacaoAcessoRequest request) {
        return SolicitacaoAcessoResponse.from(decidirUseCase.cancelar(id, request.motivoCancelamento()).solicitacao());
    }
}
