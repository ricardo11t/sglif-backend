package ifce.sglif.backend.portalpublico.interfaces;

import ifce.sglif.backend.portalpublico.domain.EstadoOperacionalLaboratorio;
import ifce.sglif.backend.portalpublico.domain.LaboratorioPublicoDetalheView;
import java.time.LocalDate;
import java.util.List;

public record LaboratorioPublicoDetalheResponse(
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
        List<EquipamentoCategoriaResumoResponse> categoriasEquipamentos) {

    public static LaboratorioPublicoDetalheResponse from(LaboratorioPublicoDetalheView view) {
        List<EquipamentoCategoriaResumoResponse> cats = view.categoriasEquipamentos() == null
                ? List.of()
                : view.categoriasEquipamentos().stream().map(EquipamentoCategoriaResumoResponse::from).toList();
        return new LaboratorioPublicoDetalheResponse(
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
                view.chamadosManutencaoAbertos(),
                cats);
    }
}
