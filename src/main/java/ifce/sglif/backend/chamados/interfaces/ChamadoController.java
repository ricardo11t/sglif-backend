package ifce.sglif.backend.chamados.interfaces;

import ifce.sglif.backend.chamados.application.AbrirChamadoManutencaoUseCase;
import ifce.sglif.backend.chamados.application.CancelarChamadoUseCase;
import ifce.sglif.backend.chamados.application.ConsultarChamadosUseCase;
import ifce.sglif.backend.chamados.application.InteragirChamadoUseCase;
import ifce.sglif.backend.chamados.application.TriarChamadoUseCase;
import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.PrioridadeChamado;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.chamados.domain.TipoChamado;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/chamados")
public class ChamadoController {

    private final ConsultarChamadosUseCase consultarChamadosUseCase;
    private final AbrirChamadoManutencaoUseCase abrirChamadoUseCase;
    private final TriarChamadoUseCase triarChamadoUseCase;
    private final InteragirChamadoUseCase interagirChamadoUseCase;
    private final CancelarChamadoUseCase cancelarChamadoUseCase;

    public ChamadoController(
            ConsultarChamadosUseCase consultarChamadosUseCase,
            AbrirChamadoManutencaoUseCase abrirChamadoUseCase,
            TriarChamadoUseCase triarChamadoUseCase,
            InteragirChamadoUseCase interagirChamadoUseCase,
            CancelarChamadoUseCase cancelarChamadoUseCase) {
        this.consultarChamadosUseCase = consultarChamadosUseCase;
        this.abrirChamadoUseCase = abrirChamadoUseCase;
        this.triarChamadoUseCase = triarChamadoUseCase;
        this.interagirChamadoUseCase = interagirChamadoUseCase;
        this.cancelarChamadoUseCase = cancelarChamadoUseCase;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE', 'ALUNO')")
    public PageResponse<ChamadoResumoResponse> listar(
            @RequestParam(required = false) StatusChamado statusChamado,
            @RequestParam(required = false) TipoChamado tipoChamado,
            @RequestParam(required = false) PrioridadeChamado prioridade,
            @RequestParam(required = false) CategoriaProblema categoriaProblema,
            @RequestParam(required = false) Long laboratorioId,
            @RequestParam(required = false) String busca,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        var result = consultarChamadosUseCase.listar(
                statusChamado, tipoChamado, prioridade, categoriaProblema, laboratorioId, busca, page, size);
        return new PageResponse<>(
                result.content().stream().map(ChamadoResumoResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE', 'ALUNO')")
    public ChamadoDetalheResponse buscarPorId(@PathVariable Long id) {
        return ChamadoDetalheResponse.from(consultarChamadosUseCase.buscarPorId(id));
    }

    @GetMapping("/laboratorios/{labId}/equipamentos-opcoes")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE', 'ALUNO')")
    public List<EquipamentoOpcaoChamadoResponse> listarEquipamentosOpcoes(@PathVariable Long labId) {
        return consultarChamadosUseCase.listarEquipamentosOpcoes(labId).stream()
                .map(EquipamentoOpcaoChamadoResponse::from)
                .toList();
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE', 'ALUNO')")
    public ResponseEntity<ChamadoDetalheResponse> abrir(@Valid @RequestBody AbrirChamadoRequest request) {
        var result = abrirChamadoUseCase.executar(new AbrirChamadoManutencaoUseCase.Command(
                request.idLabOrigem(),
                request.idEquipamento(),
                request.idDocentePresente(),
                request.categoriaProblema(),
                request.descricaoJustificativa()));
        ChamadoDetalheResponse body = ChamadoDetalheResponse.from(result.chamado());
        return ResponseEntity.created(URI.create("/api/v1/chamados/" + body.id())).body(body);
    }

    @PatchMapping("/{id}/triar")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public ChamadoDetalheResponse triar(
            @PathVariable Long id,
            @Valid @RequestBody TriarChamadoRequest request) {
        var result = triarChamadoUseCase.executar(id, new TriarChamadoUseCase.Command(
                request.categoriaProblema(),
                request.prioridade(),
                request.idTecnicoAtribuido()));
        return ChamadoDetalheResponse.from(result.chamado());
    }

    @PostMapping("/{id}/solicitar-informacao")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public ChamadoDetalheResponse solicitarInformacao(
            @PathVariable Long id,
            @Valid @RequestBody MensagemInteracaoRequest request) {
        var result = interagirChamadoUseCase.solicitarInformacao(id, request.mensagem());
        return ChamadoDetalheResponse.from(result.chamado());
    }

    @PostMapping("/{id}/responder-informacao")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE', 'ALUNO')")
    public ChamadoDetalheResponse responderInformacao(
            @PathVariable Long id,
            @Valid @RequestBody MensagemInteracaoRequest request) {
        var result = interagirChamadoUseCase.responderInformacao(id, request.mensagem());
        return ChamadoDetalheResponse.from(result.chamado());
    }

    @PostMapping("/{id}/comentarios")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO')")
    public ChamadoDetalheResponse adicionarComentarioInterno(
            @PathVariable Long id,
            @Valid @RequestBody MensagemInteracaoRequest request) {
        var result = interagirChamadoUseCase.adicionarComentarioInterno(id, request.mensagem());
        return ChamadoDetalheResponse.from(result.chamado());
    }

    @PostMapping("/{id}/cancelar")
    @PreAuthorize("hasAnyRole('ADMINISTRADOR', 'TECNICO', 'DOCENTE', 'ALUNO')")
    public ChamadoDetalheResponse cancelar(
            @PathVariable Long id,
            @Valid @RequestBody CancelarChamadoRequest request) {
        var result = cancelarChamadoUseCase.executar(id, request.motivoCancelamento());
        return ChamadoDetalheResponse.from(result.chamado());
    }
}
