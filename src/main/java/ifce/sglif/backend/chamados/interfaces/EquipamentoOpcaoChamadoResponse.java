package ifce.sglif.backend.chamados.interfaces;

import ifce.sglif.backend.chamados.domain.EquipamentoOpcaoChamadoView;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;

public record EquipamentoOpcaoChamadoResponse(
        Long idEquipamento,
        String numeroPatrimonio,
        String tagInterna,
        String categoria,
        String fabricanteModelo,
        StatusOperacionalEquipamento statusOperacional,
        boolean disponivelParaChamado,
        String protocoloChamadoAtivo) {

    public static EquipamentoOpcaoChamadoResponse from(EquipamentoOpcaoChamadoView view) {
        return new EquipamentoOpcaoChamadoResponse(
                view.idEquipamento(),
                view.numeroPatrimonio(),
                view.tagInterna(),
                view.categoria(),
                view.fabricanteModelo(),
                view.statusOperacional(),
                view.disponivelParaChamado(),
                view.protocoloChamadoAtivo());
    }
}
