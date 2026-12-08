package ifce.sglif.backend.laboratorios.domain;

import java.time.Instant;

public record DisciplinaView(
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
}
