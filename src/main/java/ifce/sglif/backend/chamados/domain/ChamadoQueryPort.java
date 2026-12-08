package ifce.sglif.backend.chamados.domain;

import ifce.sglif.backend.shared.domain.PageResult;
import java.util.List;
import java.util.Optional;

public interface ChamadoQueryPort {

    PageResult<ChamadoResumoView> listarPaginado(
            StatusChamado statusChamado,
            TipoChamado tipoChamado,
            PrioridadeChamado prioridade,
            CategoriaProblema categoriaProblema,
            Long idLaboratorio,
            String busca,
            Long somenteSolicitanteId,
            Long participanteDocenteOuSolicitanteId,
            int page,
            int size);

    Optional<ChamadoDetalheView> buscarDetalhePorId(Long idChamado, boolean incluirComentariosInternos);

    List<EquipamentoOpcaoChamadoView> listarEquipamentosOpcoesPorLaboratorio(Long idLaboratorio);
}
