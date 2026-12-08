package ifce.sglif.backend.portalpublico.domain;

import java.time.LocalDate;
import java.util.List;

public record LaboratorioPublicoDetalheView(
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
        int chamadosManutencaoAbertos,
        List<EquipamentoCategoriaResumoView> categoriasEquipamentos) {
}
