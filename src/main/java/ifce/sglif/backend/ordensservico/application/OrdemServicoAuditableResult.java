package ifce.sglif.backend.ordensservico.application;

import ifce.sglif.backend.auditoria.application.AuditableResource;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoDetalheView;
import java.util.Map;

public record OrdemServicoAuditableResult(
        OrdemServicoDetalheView ordemServico,
        AcaoAuditoria overrideAcao,
        Map<String, Object> detalhes) implements AuditableResource {

    @Override
    public Long auditableId() {
        return ordemServico.id();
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
