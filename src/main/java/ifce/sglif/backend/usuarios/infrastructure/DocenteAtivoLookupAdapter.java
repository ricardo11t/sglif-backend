package ifce.sglif.backend.usuarios.infrastructure;

import ifce.sglif.backend.usuarios.domain.DocenteAtivoLookupPort;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class DocenteAtivoLookupAdapter implements DocenteAtivoLookupPort {

    private final UsuarioRepository usuarioRepository;

    public DocenteAtivoLookupAdapter(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public Optional<DocenteCadastroStatus> buscarPorId(Long idUsuario) {
        return usuarioRepository.buscarPorId(idUsuario)
                .map(u -> new DocenteCadastroStatus(
                        u.getId(),
                        u.getNomeCompleto().valor(),
                        u.getPerfilAcesso(),
                        u.getStatusConta()));
    }
}
