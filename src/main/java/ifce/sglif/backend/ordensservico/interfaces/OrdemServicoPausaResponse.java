package ifce.sglif.backend.ordensservico.interfaces;

import ifce.sglif.backend.ordensservico.domain.OrdemServicoPausaView;
import java.time.Instant;

public record OrdemServicoPausaResponse(
        Long id,
        Long idOs,
        String motivo,
        Instant inicioPausa,
        Instant fimPausa,
        long duracaoSegundos) {

    public static OrdemServicoPausaResponse from(OrdemServicoPausaView view) {
        return new OrdemServicoPausaResponse(
                view.id(),
                view.idOs(),
                view.motivo(),
                view.inicioPausa(),
                view.fimPausa(),
                view.duracaoSegundos());
    }
}
