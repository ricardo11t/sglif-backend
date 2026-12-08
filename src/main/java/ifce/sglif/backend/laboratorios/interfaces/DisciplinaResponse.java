package ifce.sglif.backend.laboratorios.interfaces;

import ifce.sglif.backend.laboratorios.domain.DisciplinaView;
import java.time.Instant;

public record DisciplinaResponse(
        Long id,
        String codigo,
        String nome,
        String periodoLetivo,
        Long idDocente,
        String nomeDocente,
        String matriculaDocente,
        Long idLaboratorio,
        String nomeLaboratorio,
        String bloco,
        String sala,
        boolean ativo,
        Instant dataCadastro) {

    public static DisciplinaResponse from(DisciplinaView view) {
        return new DisciplinaResponse(
                view.id(),
                view.codigo(),
                view.nome(),
                view.periodoLetivo(),
                view.idDocente(),
                view.nomeDocente(),
                view.matriculaDocente(),
                view.idLaboratorio(),
                view.nomeLaboratorio(),
                view.bloco(),
                view.sala(),
                view.ativo(),
                view.dataCadastro());
    }
}
