package ifce.sglif.backend.laboratorios.domain;

import java.time.Instant;
import java.time.LocalDate;

public record VinculoDocenteView(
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
}
