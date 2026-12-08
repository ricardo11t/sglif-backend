package ifce.sglif.backend.auth.domain;

import java.time.Instant;
import java.util.Optional;

public interface TokenPrimeiroAcessoRepository {

    TokenPrimeiroAcesso salvar(TokenPrimeiroAcesso token);

    Optional<TokenPrimeiroAcesso> buscarMaisRecentePendentePorUsuario(Long idUsuario);

    void revogarPendentesPorUsuario(Long idUsuario, Instant agora);
}
