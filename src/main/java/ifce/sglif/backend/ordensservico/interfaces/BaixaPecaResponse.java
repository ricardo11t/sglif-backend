package ifce.sglif.backend.ordensservico.interfaces;

import ifce.sglif.backend.ordensservico.domain.BaixaPecaView;
import java.time.Instant;

public record BaixaPecaResponse(
        Long id,
        Long idOs,
        Long idPeca,
        String codigoSku,
        String descricaoPeca,
        int quantidade,
        Instant dataBaixa) {

    public static BaixaPecaResponse from(BaixaPecaView view) {
        return new BaixaPecaResponse(
                view.id(),
                view.idOs(),
                view.idPeca(),
                view.codigoSku(),
                view.descricaoPeca(),
                view.quantidade(),
                view.dataBaixa());
    }
}
