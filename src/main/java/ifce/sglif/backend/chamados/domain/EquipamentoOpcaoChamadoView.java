package ifce.sglif.backend.chamados.domain;

import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;

public record EquipamentoOpcaoChamadoView(
        Long idEquipamento,
        String numeroPatrimonio,
        String tagInterna,
        String categoria,
        String fabricanteModelo,
        StatusOperacionalEquipamento statusOperacional,
        boolean disponivelParaChamado,
        String protocoloChamadoAtivo) {
}
