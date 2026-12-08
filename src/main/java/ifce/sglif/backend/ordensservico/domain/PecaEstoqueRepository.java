package ifce.sglif.backend.ordensservico.domain;

import java.time.Instant;
import java.util.Optional;

public interface PecaEstoqueRepository {

    PecaEstoque salvar(PecaEstoque peca);

    Optional<PecaEstoque> buscarPorId(Long idPeca);

    boolean existePorCodigoSku(String codigoSku);

    boolean debitarSaldoAtomico(Long idPeca, int quantidade, Instant agora);
}
