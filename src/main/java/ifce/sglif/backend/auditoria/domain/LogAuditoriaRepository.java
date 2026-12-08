package ifce.sglif.backend.auditoria.domain;

import ifce.sglif.backend.shared.domain.PageResult;

public interface LogAuditoriaRepository {

    void salvar(LogAuditoria log);

    PageResult<LogAuditoriaView> buscarPaginado(FiltroAuditoria filtro, int page, int size);
}
