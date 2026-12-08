package ifce.sglif.backend.laboratorios.domain;

import java.time.Instant;
import java.time.LocalDate;

public record LaboratorioResumo(
        Long id,
        String nomeIdentificacao,
        String bloco,
        String sala,
        String curso,
        Integer capacidadeAlunos,
        StatusLaboratorio statusLaboratorio,
        LocalDate previsaoRetorno,
        Instant dataCadastro,
        Instant atualizadoEm,
        boolean vinculadoAoDocente) {

    public static LaboratorioResumo from(Laboratorio lab, boolean vinculadoAoDocente) {
        return new LaboratorioResumo(
                lab.getId(),
                lab.getNomeIdentificacao(),
                lab.getBloco(),
                lab.getSala(),
                lab.getCurso(),
                lab.getCapacidadeAlunos(),
                lab.getStatusLaboratorio(),
                lab.getPrevisaoRetorno(),
                lab.getDataCadastro(),
                lab.getAtualizadoEm(),
                vinculadoAoDocente);
    }
}
