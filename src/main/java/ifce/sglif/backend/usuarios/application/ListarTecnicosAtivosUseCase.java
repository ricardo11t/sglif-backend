package ifce.sglif.backend.usuarios.application;

import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import ifce.sglif.backend.usuarios.domain.UsuarioResumo;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListarTecnicosAtivosUseCase {

    private final UsuarioRepository usuarioRepository;

    public ListarTecnicosAtivosUseCase(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Transactional(readOnly = true)
    public List<UsuarioResumo> executar(String busca) {
        return usuarioRepository.listarTecnicosAtivos(busca);
    }
}
