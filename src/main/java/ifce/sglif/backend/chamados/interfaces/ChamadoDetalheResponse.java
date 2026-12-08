package ifce.sglif.backend.chamados.interfaces;

import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.ChamadoDetalheView;
import ifce.sglif.backend.chamados.domain.PrioridadeChamado;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.chamados.domain.TipoChamado;
import java.time.Instant;
import java.util.List;

public record ChamadoDetalheResponse(
        Long id,
        String protocolo,
        TipoChamado tipoChamado,
        CategoriaProblema categoriaProblema,
        PrioridadeChamado prioridade,
        StatusChamado statusChamado,
        Long idLabOrigem,
        String labOrigemNome,
        String labOrigemBloco,
        String labOrigemSala,
        Long idLabDestino,
        String labDestinoNome,
        Long idEquipamento,
        String equipamentoPatrimonio,
        String equipamentoTagInterna,
        String equipamentoCategoria,
        String equipamentoModelo,
        Long idSolicitante,
        String solicitanteNome,
        String solicitantePerfil,
        Long idDocentePresente,
        String docentePresenteNome,
        Long idTecnicoAtribuido,
        String tecnicoAtribuidoNome,
        String descricaoJustificativa,
        String motivoCancelamento,
        Long idOrdemServico,
        String statusOrdemServico,
        Instant dataAbertura,
        Instant dataTriagem,
        Instant dataFechamento,
        Instant atualizadoEm,
        List<ChamadoInteracaoResponse> interacoes) {

    public static ChamadoDetalheResponse from(ChamadoDetalheView view) {
        List<ChamadoInteracaoResponse> interacoes = view.interacoes() == null
                ? List.of()
                : view.interacoes().stream().map(ChamadoInteracaoResponse::from).toList();
        return new ChamadoDetalheResponse(
                view.id(),
                view.protocolo(),
                view.tipoChamado(),
                view.categoriaProblema(),
                view.prioridade(),
                view.statusChamado(),
                view.idLabOrigem(),
                view.labOrigemNome(),
                view.labOrigemBloco(),
                view.labOrigemSala(),
                view.idLabDestino(),
                view.labDestinoNome(),
                view.idEquipamento(),
                view.equipamentoPatrimonio(),
                view.equipamentoTagInterna(),
                view.equipamentoCategoria(),
                view.equipamentoModelo(),
                view.idSolicitante(),
                view.solicitanteNome(),
                view.solicitantePerfil(),
                view.idDocentePresente(),
                view.docentePresenteNome(),
                view.idTecnicoAtribuido(),
                view.tecnicoAtribuidoNome(),
                view.descricaoJustificativa(),
                view.motivoCancelamento(),
                view.idOrdemServico(),
                view.statusOrdemServico(),
                view.dataAbertura(),
                view.dataTriagem(),
                view.dataFechamento(),
                view.atualizadoEm(),
                interacoes);
    }
}
