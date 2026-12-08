package ifce.sglif.backend.ordensservico.application;

import ifce.sglif.backend.auditoria.application.AuditableResource;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.ordensservico.domain.PecaEstoqueView;
import java.util.Map;

public record PecaEstoqueAuditableResult(
        PecaEstoqueView peca,
        AcaoAuditoria overrideAcao,
        Map<String, Object> detalhes) implements AuditableResource {

    @Override
    public Long auditableId() {
        return peca.id();
    }

    @Override
    public AcaoAuditoria resolveAcao(AcaoAuditoria defaultAcao) {
        return overrideAcao != null ? overrideAcao : defaultAcao;
    }

    @Override
    public Map<String, Object> auditableDetalhes() {
        return detalhes;
    }
}
