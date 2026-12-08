package ifce.sglif.backend.auth.infrastructure;

import ifce.sglif.backend.auth.domain.RefreshToken;
import ifce.sglif.backend.auth.domain.RefreshTokenRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class RefreshTokenRepositoryAdapter implements RefreshTokenRepository {

    private final RefreshTokenJpaRepository jpaRepository;

    public RefreshTokenRepositoryAdapter(RefreshTokenJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public RefreshToken salvar(RefreshToken token) {
        RefreshTokenJpaEntity entity = new RefreshTokenJpaEntity();
        entity.setId(token.getId());
        entity.setIdUsuario(token.getIdUsuario());
        entity.setTokenHash(token.getTokenHash());
        entity.setExpiraEm(token.getExpiraEm());
        entity.setRevogadoEm(token.getRevogadoEm());
        entity.setCriadoEm(token.getCriadoEm());
        entity.setIpOrigem(token.getIpOrigem());
        return toDomain(jpaRepository.save(entity));
    }

    @Override
    public Optional<RefreshToken> buscarPorHash(String tokenHash) {
        return jpaRepository.findByTokenHash(tokenHash).map(this::toDomain);
    }

    @Override
    public void revogarTodosAtivosDoUsuario(Long idUsuario, Instant agora) {
        jpaRepository.revogarTodosAtivosDoUsuario(idUsuario, agora);
    }

    private RefreshToken toDomain(RefreshTokenJpaEntity entity) {
        return RefreshToken.reconstituir(
                entity.getId(),
                entity.getIdUsuario(),
                entity.getTokenHash(),
                entity.getExpiraEm(),
                entity.getRevogadoEm(),
                entity.getCriadoEm(),
                entity.getIpOrigem());
    }
}
