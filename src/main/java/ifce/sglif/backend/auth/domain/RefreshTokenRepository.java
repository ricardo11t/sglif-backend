package ifce.sglif.backend.auth.domain;

import java.time.Instant;
import java.util.Optional;

public interface RefreshTokenRepository {

    RefreshToken salvar(RefreshToken token);

    Optional<RefreshToken> buscarPorHash(String tokenHash);

    void revogarTodosAtivosDoUsuario(Long idUsuario, Instant agora);
}
