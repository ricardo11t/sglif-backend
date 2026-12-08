package ifce.sglif.backend.ordensservico.domain;

import java.time.Instant;

public record BaixaPecaView(
        Long id,
        Long idOs,
        Long idPeca,
        String codigoSku,
        String descricaoPeca,
        int quantidade,
        Instant dataBaixa) {
}
