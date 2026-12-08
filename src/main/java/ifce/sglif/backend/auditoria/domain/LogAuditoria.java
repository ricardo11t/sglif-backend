package ifce.sglif.backend.auditoria.domain;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public record LogAuditoria(
        Long id,
        Long idUsuario,
        AcaoAuditoria acaoRealizada,
        String entidadeAfetada,
        Long idRegistroAfetado,
        Map<String, Object> detalhes,
        Instant timestampExato,
        String ipOrigem) {

    public static LogAuditoria registrar(
            Long idUsuario,
            AcaoAuditoria acaoRealizada,
            String entidadeAfetada,
            Long idRegistroAfetado,
            Map<String, Object> detalhes,
            Instant timestampExato,
            String ipOrigem) {
        Objects.requireNonNull(idUsuario, "idUsuario obrigatório para auditoria (RF-11)");
        Objects.requireNonNull(acaoRealizada, "acaoRealizada obrigatória");
        Objects.requireNonNull(entidadeAfetada, "entidadeAfetada obrigatória");
        Objects.requireNonNull(idRegistroAfetado, "idRegistroAfetado obrigatório");
        Objects.requireNonNull(timestampExato, "timestampExato obrigatório");
        return new LogAuditoria(
                null,
                idUsuario,
                acaoRealizada,
                entidadeAfetada,
                idRegistroAfetado,
                detalhes == null ? null : Map.copyOf(detalhes),
                timestampExato,
                ipOrigem);
    }
}
