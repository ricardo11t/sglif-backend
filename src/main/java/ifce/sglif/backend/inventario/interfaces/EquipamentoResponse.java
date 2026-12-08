package ifce.sglif.backend.inventario.interfaces;

import ifce.sglif.backend.inventario.domain.EquipamentoView;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
import java.time.Instant;

public record EquipamentoResponse(
        Long id,
        Long idLaboratorio,
        String laboratorioNome,
        String laboratorioBloco,
        String laboratorioSala,
        String numeroPatrimonio,
        String tagInterna,
        String categoria,
        String fabricanteModelo,
        StatusOperacionalEquipamento statusOperacional,
        boolean possuiOrdemServicoAberta,
        Long idChamadoMovimentacaoAtiva,
        String protocoloMovimentacaoAtiva,
        Instant dataCadastro,
        Instant atualizadoEm,
        Instant excluidoEm) {

    public static EquipamentoResponse from(EquipamentoView view) {
        return new EquipamentoResponse(
                view.id(),
                view.idLaboratorio(),
                view.laboratorioNome(),
                view.laboratorioBloco(),
                view.laboratorioSala(),
                view.numeroPatrimonio(),
                view.tagInterna(),
                view.categoria(),
                view.fabricanteModelo(),
                view.statusOperacional(),
                view.possuiOrdemServicoAberta(),
                view.idChamadoMovimentacaoAtiva(),
                view.protocoloMovimentacaoAtiva(),
                view.dataCadastro(),
                view.atualizadoEm(),
                view.excluidoEm());
    }
}
