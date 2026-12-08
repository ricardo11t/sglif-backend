package ifce.sglif.backend.auditoria.domain;

import java.time.Instant;
import java.util.Map;

public record LogAuditoriaView(
        Long id,
        Long idUsuario,
        String nomeUsuario,
        String emailUsuario,
        String acaoRealizada,
        String entidadeAfetada,
        Long idRegistroAfetado,
        Map<String, Object> detalhes,
        Instant timestampExato,
        String ipOrigem) {
}
