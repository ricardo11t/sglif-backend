package ifce.sglif.backend.portalpublico.interfaces;

import ifce.sglif.backend.portalpublico.domain.EstadoOperacionalLaboratorio;
import ifce.sglif.backend.portalpublico.domain.LaboratorioPublicoResumoView;
import java.time.LocalDate;

public record LaboratorioPublicoResumoResponse(
        Long id,
        String nomeIdentificacao,
        String bloco,
        String sala,
        String curso,
        Integer capacidadeAlunos,
        String statusCadastro,
        EstadoOperacionalLaboratorio estadoOperacional,
        LocalDate previsaoRetorno,
        String mensagemIndisponibilidade,
        int equipamentosTotais,
        int equipamentosOperacionais,
        int equipamentosComDefeito,
        int equipamentosEmManutencao,
        int chamadosManutencaoAbertos) {

    public static LaboratorioPublicoResumoResponse from(LaboratorioPublicoResumoView view) {
        return new LaboratorioPublicoResumoResponse(
                view.id(),
                view.nomeIdentificacao(),
                view.bloco(),
                view.sala(),
                view.curso(),
                view.capacidadeAlunos(),
                view.statusCadastro(),
                view.estadoOperacional(),
                view.previsaoRetorno(),
                view.mensagemIndisponibilidade(),
                view.equipamentosTotais(),
                view.equipamentosOperacionais(),
                view.equipamentosComDefeito(),
                view.equipamentosEmManutencao(),
                view.chamadosManutencaoAbertos());
    }
}
