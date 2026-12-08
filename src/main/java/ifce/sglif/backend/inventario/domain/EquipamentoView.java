package ifce.sglif.backend.inventario.domain;

import java.time.Instant;

public record EquipamentoView(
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
}
