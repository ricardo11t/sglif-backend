package ifce.sglif.backend.usuarios.infrastructure;

import ifce.sglif.backend.usuarios.domain.EmailInstitucional;
import ifce.sglif.backend.usuarios.domain.MatriculaSiape;
import ifce.sglif.backend.usuarios.domain.NomeCompleto;
import ifce.sglif.backend.usuarios.domain.Usuario;
import org.springframework.stereotype.Component;

@Component
public class UsuarioJpaMapper {

    public Usuario toDomain(UsuarioJpaEntity entity) {
        return Usuario.reconstituir(
                entity.getId(),
                new NomeCompleto(entity.getNomeCompleto()),
                new MatriculaSiape(entity.getMatriculaSiape()),
                new EmailInstitucional(entity.getEmailInstitucional()),
                entity.getSenhaHash(),
                entity.getPerfilAcesso(),
                entity.getStatusConta(),
                entity.getDataCadastro(),
                entity.getAtualizadoEm(),
                entity.getExcluidoEm(),
                entity.getTokenVersion());
    }

    public UsuarioJpaEntity toEntity(Usuario domain) {
        UsuarioJpaEntity entity = new UsuarioJpaEntity();
        entity.setId(domain.getId());
        entity.setNomeCompleto(domain.getNomeCompleto().valor());
        entity.setMatriculaSiape(domain.getMatriculaSiape().valor());
        entity.setEmailInstitucional(domain.getEmailInstitucional().valor());
        entity.setSenhaHash(domain.getSenhaHash());
        entity.setPerfilAcesso(domain.getPerfilAcesso());
        entity.setStatusConta(domain.getStatusConta());
        entity.setDataCadastro(domain.getDataCadastro());
        entity.setAtualizadoEm(domain.getAtualizadoEm());
        entity.setExcluidoEm(domain.getExcluidoEm());
        entity.setTokenVersion(domain.getTokenVersion());
        return entity;
    }
}
