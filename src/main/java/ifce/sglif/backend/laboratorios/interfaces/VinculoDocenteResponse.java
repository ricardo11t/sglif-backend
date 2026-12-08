package ifce.sglif.backend.laboratorios.interfaces;

import ifce.sglif.backend.laboratorios.domain.TipoVinculo;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteView;
import java.time.Instant;
import java.time.LocalDate;

public record VinculoDocenteResponse(
        Long id,
        Long idDocente,
        String nomeDocente,
        String matriculaDocente,
        String emailDocente,
        Long idLaboratorio,
        Long idDisciplina,
        String codigoDisciplina,
        String nomeDisciplina,
        TipoVinculo tipoVinculo,
        boolean ativo,
        LocalDate dataInicioAcesso,
        LocalDate dataFimAcesso,
        Instant dataVinculo,
        Instant excluidoEm) {

    public static VinculoDocenteResponse from(VinculoDocenteView view) {
        return new VinculoDocenteResponse(
                view.id(),
                view.idDocente(),
                view.nomeDocente(),
                view.matriculaDocente(),
                view.emailDocente(),
                view.idLaboratorio(),
                view.idDisciplina(),
                view.codigoDisciplina(),
                view.nomeDisciplina(),
                view.tipoVinculo(),
                view.ativo(),
                view.dataInicioAcesso(),
                view.dataFimAcesso(),
                view.dataVinculo(),
                view.excluidoEm());
    }
}
