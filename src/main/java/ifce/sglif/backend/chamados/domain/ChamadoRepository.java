package ifce.sglif.backend.chamados.domain;

import java.util.Optional;

public interface ChamadoRepository {

    Chamado salvar(Chamado chamado);

    Optional<Chamado> buscarPorId(Long id);

    boolean existeChamadoManutencaoAbertoParaEquipamento(Long idEquipamento);

    Optional<String> buscarProtocoloAtivoPorEquipamento(Long idEquipamento);

    boolean possuiOrdemServicoVinculada(Long idChamado);

    Optional<String> buscarProtocoloSolicitacaoAcessoAtiva(Long idDocente, Long idLaboratorio);

    Optional<Chamado> buscarMovimentacaoAbertaPorEquipamento(Long idEquipamento);
}
