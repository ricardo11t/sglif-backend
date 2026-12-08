package ifce.sglif.backend.ordensservico.domain;

import java.time.Instant;

public record OrdemServicoPausaView(
        Long id,
        Long idOs,
        String motivo,
        Instant inicioPausa,
        Instant fimPausa,
        long duracaoSegundos) {
}
