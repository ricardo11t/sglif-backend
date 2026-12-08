package ifce.sglif.backend.chamados.domain;

import java.util.List;

public interface ChamadoInteracaoRepository {

    ChamadoInteracao salvar(ChamadoInteracao interacao);

    List<ChamadoInteracaoView> listarPorChamado(Long idChamado, boolean incluirComentariosInternos);
}
