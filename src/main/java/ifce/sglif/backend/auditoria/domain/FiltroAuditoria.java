package ifce.sglif.backend.auditoria.domain;

import java.time.Instant;

public record FiltroAuditoria(
        String entidade,
        AcaoAuditoria acao,
        Long idUsuario,
        Instant inicio,
        Instant fim) {
}
