package ifce.sglif.backend.usuarios.domain;

import java.time.Instant;

public interface SessaoRevogacaoPort {

    void revogarTodasDoUsuario(Long idUsuario, Instant agora);
}
