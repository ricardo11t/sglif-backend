package ifce.sglif.backend.inventario.domain;

import ifce.sglif.backend.chamados.domain.StatusChamado;
import java.time.Instant;

public record MovimentacaoView(
        Long idChamado,
        String protocolo,
        StatusChamado statusChamado,
        Long idEquipamento,
        String numeroPatrimonio,
        String tagInterna,
        String categoriaEquipamento,
        Long idLabOrigem,
        String labOrigemNome,
        String labOrigemBloco,
        String labOrigemSala,
        Long idLabDestino,
        String labDestinoNome,
        String labDestinoBloco,
        String labDestinoSala,
        Long idSolicitante,
        String solicitanteNome,
        String justificativa,
        String motivoCancelamento,
        Instant dataAbertura,
        Instant dataFechamento,
        Instant atualizadoEm) {
}
