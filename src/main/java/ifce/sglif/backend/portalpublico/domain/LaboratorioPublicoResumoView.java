package ifce.sglif.backend.portalpublico.domain;

import java.time.LocalDate;

public record LaboratorioPublicoResumoView(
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
}
