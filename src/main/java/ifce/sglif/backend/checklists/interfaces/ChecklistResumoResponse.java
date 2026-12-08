package ifce.sglif.backend.checklists.interfaces;

import ifce.sglif.backend.checklists.domain.ChecklistResumoView;
import java.time.Instant;

public record ChecklistResumoResponse(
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
        int totalAusentes) {

    public static ChecklistResumoResponse from(ChecklistResumoView view) {
        return new ChecklistResumoResponse(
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
                view.totalAusentes());
    }
}
