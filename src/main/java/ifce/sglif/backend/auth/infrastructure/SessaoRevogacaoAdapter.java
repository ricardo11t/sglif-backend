package ifce.sglif.backend.auth.infrastructure;

import ifce.sglif.backend.auth.domain.RefreshTokenRepository;
import ifce.sglif.backend.usuarios.domain.SessaoRevogacaoPort;
import java.time.Instant;
import org.springframework.stereotype.Component;

@Component
public class SessaoRevogacaoAdapter implements SessaoRevogacaoPort {

    private final RefreshTokenRepository refreshTokenRepository;

    public SessaoRevogacaoAdapter(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Override
    public void revogarTodasDoUsuario(Long idUsuario, Instant agora) {
        refreshTokenRepository.revogarTodosAtivosDoUsuario(idUsuario, agora);
    }
}
