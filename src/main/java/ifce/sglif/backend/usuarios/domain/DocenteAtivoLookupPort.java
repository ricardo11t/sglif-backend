package ifce.sglif.backend.usuarios.domain;

import java.util.Optional;

public interface DocenteAtivoLookupPort {

    Optional<DocenteCadastroStatus> buscarPorId(Long idUsuario);

    record DocenteCadastroStatus(
            Long id,
            String nomeCompleto,
            PerfilAcesso perfilAcesso,
            StatusConta statusConta) {

        public boolean podeSerVinculado() {
            return perfilAcesso == PerfilAcesso.DOCENTE && statusConta == StatusConta.ATIVO;
        }
    }
}
