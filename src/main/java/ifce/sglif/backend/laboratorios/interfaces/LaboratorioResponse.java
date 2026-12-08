package ifce.sglif.backend.laboratorios.interfaces;

import ifce.sglif.backend.laboratorios.domain.LaboratorioResumo;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import java.time.Instant;
import java.time.LocalDate;

public record LaboratorioResponse(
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

    public static LaboratorioResponse from(LaboratorioResumo resumo) {
        return new LaboratorioResponse(
                resumo.id(),
                resumo.nomeIdentificacao(),
                resumo.bloco(),
                resumo.sala(),
                resumo.curso(),
                resumo.capacidadeAlunos(),
                resumo.statusLaboratorio(),
                resumo.previsaoRetorno(),
                resumo.dataCadastro(),
                resumo.atualizadoEm(),
                resumo.vinculadoAoDocente());
    }
}
