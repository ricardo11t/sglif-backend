package ifce.sglif.backend.auditoria.application;

import ifce.sglif.backend.auditoria.domain.FiltroAuditoria;
import ifce.sglif.backend.auditoria.domain.LogAuditoriaRepository;
import ifce.sglif.backend.auditoria.domain.LogAuditoriaView;
import ifce.sglif.backend.shared.domain.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarAuditoriaUseCase {

    private final LogAuditoriaRepository repository;

    public ConsultarAuditoriaUseCase(LogAuditoriaRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResult<LogAuditoriaView> executar(FiltroAuditoria filtro, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return repository.buscarPaginado(filtro, safePage, safeSize);
    }
}
