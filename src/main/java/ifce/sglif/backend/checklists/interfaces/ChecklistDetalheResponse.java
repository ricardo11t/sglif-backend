package ifce.sglif.backend.checklists.interfaces;

import ifce.sglif.backend.checklists.domain.ChecklistDetalheView;
import java.time.Instant;
import java.util.List;

public record ChecklistDetalheResponse(
        Long id,
        Long idLaboratorio,
        String laboratorioNome,
        String laboratorioBloco,
        String laboratorioSala,
        Long idResponsavel,
        String responsavelNome,
        Instant dataHoraChecklist,
        String observacoesGerais,
        int totalItens,
        int totalOperacionais,
        int totalDefeitos,
        int totalAusentes,
        List<ChecklistItemDetalheResponse> itens) {

    public static ChecklistDetalheResponse from(ChecklistDetalheView view) {
        return new ChecklistDetalheResponse(
                view.id(),
                view.idLaboratorio(),
                view.laboratorioNome(),
                view.laboratorioBloco(),
                view.laboratorioSala(),
                view.idResponsavel(),
                view.responsavelNome(),
                view.dataHoraChecklist(),
                view.observacoesGerais(),
                view.totalItens(),
                view.totalOperacionais(),
                view.totalDefeitos(),
                view.totalAusentes(),
                view.itens().stream().map(ChecklistItemDetalheResponse::from).toList());
    }
}
