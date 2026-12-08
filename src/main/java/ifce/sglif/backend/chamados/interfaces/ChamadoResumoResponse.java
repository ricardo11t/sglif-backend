package ifce.sglif.backend.chamados.interfaces;

import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.ChamadoResumoView;
import ifce.sglif.backend.chamados.domain.PrioridadeChamado;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.chamados.domain.TipoChamado;
import java.time.Instant;

public record ChamadoResumoResponse(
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
        Long idEquipamento,
        String equipamentoPatrimonio,
        String equipamentoTagInterna,
        String equipamentoCategoria,
        Long idSolicitante,
        String solicitanteNome,
        String solicitantePerfil,
        Long idDocentePresente,
        String docentePresenteNome,
        Long idTecnicoAtribuido,
        String tecnicoAtribuidoNome,
        Long idOrdemServico,
        String statusOrdemServico,
        Instant dataAbertura,
        Instant dataTriagem,
        Instant dataFechamento,
        Instant atualizadoEm) {

    public static ChamadoResumoResponse from(ChamadoResumoView view) {
        return new ChamadoResumoResponse(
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
                view.idEquipamento(),
                view.equipamentoPatrimonio(),
                view.equipamentoTagInterna(),
                view.equipamentoCategoria(),
                view.idSolicitante(),
                view.solicitanteNome(),
                view.solicitantePerfil(),
                view.idDocentePresente(),
                view.docentePresenteNome(),
                view.idTecnicoAtribuido(),
                view.tecnicoAtribuidoNome(),
                view.idOrdemServico(),
                view.statusOrdemServico(),
                view.dataAbertura(),
                view.dataTriagem(),
                view.dataFechamento(),
                view.atualizadoEm());
    }
}
