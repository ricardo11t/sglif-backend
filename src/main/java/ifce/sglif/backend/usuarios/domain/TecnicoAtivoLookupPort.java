package ifce.sglif.backend.usuarios.domain;

import java.util.Optional;

public interface TecnicoAtivoLookupPort {

    Optional<TecnicoCadastroStatus> buscarPorId(Long idUsuario);

    record TecnicoCadastroStatus(
            Long id,
            String nomeCompleto,
            PerfilAcesso perfilAcesso,
            StatusConta statusConta) {

        public boolean podeAtuarComoTecnico() {
            return (perfilAcesso == PerfilAcesso.TECNICO || perfilAcesso == PerfilAcesso.ADMINISTRADOR)
                    && statusConta == StatusConta.ATIVO;
        }
    }
}
