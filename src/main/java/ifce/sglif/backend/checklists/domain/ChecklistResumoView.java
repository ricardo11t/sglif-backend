package ifce.sglif.backend.checklists.domain;

import java.time.Instant;

public record ChecklistResumoView(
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
}
