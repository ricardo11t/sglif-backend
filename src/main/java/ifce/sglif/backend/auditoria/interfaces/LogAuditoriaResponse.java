package ifce.sglif.backend.auditoria.interfaces;

import ifce.sglif.backend.auditoria.domain.LogAuditoriaView;
import java.time.Instant;
import java.util.Map;

public record LogAuditoriaResponse(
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

    public static LogAuditoriaResponse from(LogAuditoriaView view) {
        return new LogAuditoriaResponse(
                view.id(),
                view.idUsuario(),
                view.nomeUsuario(),
                view.emailUsuario(),
                view.acaoRealizada(),
                view.entidadeAfetada(),
                view.idRegistroAfetado(),
                view.detalhes(),
                view.timestampExato(),
                view.ipOrigem());
    }
}
