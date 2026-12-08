package ifce.sglif.backend.inventario.interfaces;

import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.inventario.domain.MovimentacaoView;
import java.time.Instant;

public record MovimentacaoResponse(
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

    public static MovimentacaoResponse from(MovimentacaoView view) {
        return new MovimentacaoResponse(
                view.idChamado(),
                view.protocolo(),
                view.statusChamado(),
                view.idEquipamento(),
                view.numeroPatrimonio(),
                view.tagInterna(),
                view.categoriaEquipamento(),
                view.idLabOrigem(),
                view.labOrigemNome(),
                view.labOrigemBloco(),
                view.labOrigemSala(),
                view.idLabDestino(),
                view.labDestinoNome(),
                view.labDestinoBloco(),
                view.labDestinoSala(),
                view.idSolicitante(),
                view.solicitanteNome(),
                view.justificativa(),
                view.motivoCancelamento(),
                view.dataAbertura(),
                view.dataFechamento(),
                view.atualizadoEm());
    }
}
