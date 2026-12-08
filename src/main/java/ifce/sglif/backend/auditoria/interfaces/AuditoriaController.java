package ifce.sglif.backend.auditoria.interfaces;

import ifce.sglif.backend.auditoria.application.ConsultarAuditoriaUseCase;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.auditoria.domain.FiltroAuditoria;
import ifce.sglif.backend.shared.interfaces.PageResponse;
import java.time.Instant;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auditoria")
public class AuditoriaController {

    private final ConsultarAuditoriaUseCase consultarAuditoriaUseCase;

    public AuditoriaController(ConsultarAuditoriaUseCase consultarAuditoriaUseCase) {
        this.consultarAuditoriaUseCase = consultarAuditoriaUseCase;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public PageResponse<LogAuditoriaResponse> listar(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String entidade,
            @RequestParam(required = false) AcaoAuditoria acao,
            @RequestParam(required = false) Long idUsuario,
            @RequestParam(required = false) Instant inicio,
            @RequestParam(required = false) Instant fim) {
        var filtro = new FiltroAuditoria(entidade, acao, idUsuario, inicio, fim);
        var result = consultarAuditoriaUseCase.executar(filtro, page, size);
        return new PageResponse<>(
                result.content().stream().map(LogAuditoriaResponse::from).toList(),
                result.page(),
                result.size(),
                result.totalElements(),
                result.totalPages());
    }
}
