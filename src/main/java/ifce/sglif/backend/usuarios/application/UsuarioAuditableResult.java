package ifce.sglif.backend.usuarios.application;

import ifce.sglif.backend.auditoria.application.AuditableResource;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;
import java.util.Map;

public record UsuarioAuditableResult(
        UsuarioResumo usuario,
        AcaoAuditoria overrideAcao,
        Map<String, Object> detalhes) implements AuditableResource {

    public UsuarioAuditableResult(UsuarioResumo usuario) {
        this(usuario, null, null);
    }

    @Override
    public Long auditableId() {
        return usuario.id();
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
