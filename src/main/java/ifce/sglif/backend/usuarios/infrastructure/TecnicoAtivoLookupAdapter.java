package ifce.sglif.backend.usuarios.infrastructure;

import ifce.sglif.backend.usuarios.domain.TecnicoAtivoLookupPort;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class TecnicoAtivoLookupAdapter implements TecnicoAtivoLookupPort {

    private final UsuarioRepository usuarioRepository;

    public TecnicoAtivoLookupAdapter(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public Optional<TecnicoCadastroStatus> buscarPorId(Long idUsuario) {
        return usuarioRepository.buscarPorId(idUsuario)
                .map(u -> new TecnicoCadastroStatus(
                        u.getId(),
                        u.getNomeCompleto().valor(),
                        u.getPerfilAcesso(),
                        u.getStatusConta()));
    }
}
