package ifce.sglif.backend.auth.infrastructure;

import ifce.sglif.backend.auth.domain.TokenPrimeiroAcesso;
import ifce.sglif.backend.auth.domain.TokenPrimeiroAcessoRepository;
import java.time.Instant;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class TokenPrimeiroAcessoRepositoryAdapter implements TokenPrimeiroAcessoRepository {

    private final TokenPrimeiroAcessoJpaRepository jpaRepository;

    public TokenPrimeiroAcessoRepositoryAdapter(TokenPrimeiroAcessoJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public TokenPrimeiroAcesso salvar(TokenPrimeiroAcesso token) {
        TokenPrimeiroAcessoJpaEntity entity = toEntity(token);
        TokenPrimeiroAcessoJpaEntity saved = jpaRepository.saveAndFlush(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<TokenPrimeiroAcesso> buscarMaisRecentePendentePorUsuario(Long idUsuario) {
        return jpaRepository.findLatestPendingByUsuario(idUsuario).map(this::toDomain);
    }

    @Override
    public void revogarPendentesPorUsuario(Long idUsuario, Instant agora) {
        jpaRepository.revokePendingByUsuario(idUsuario, agora);
    }

    private TokenPrimeiroAcessoJpaEntity toEntity(TokenPrimeiroAcesso domain) {
        TokenPrimeiroAcessoJpaEntity entity = new TokenPrimeiroAcessoJpaEntity();
        entity.setId(domain.getId());
        entity.setIdUsuario(domain.getIdUsuario());
        entity.setCodigoHash(domain.getCodigoHash());
        entity.setTentativas((short) domain.getTentativas());
        entity.setExpiraEm(domain.getExpiraEm());
        entity.setUsadoEm(domain.getUsadoEm());
        entity.setRevogadoEm(domain.getRevogadoEm());
        entity.setCriadoEm(domain.getCriadoEm());
        return entity;
    }

    private TokenPrimeiroAcesso toDomain(TokenPrimeiroAcessoJpaEntity entity) {
        return TokenPrimeiroAcesso.reconstituir(
                entity.getId(),
                entity.getIdUsuario(),
                entity.getCodigoHash(),
                entity.getTentativas(),
                entity.getExpiraEm(),
                entity.getUsadoEm(),
                entity.getRevogadoEm(),
                entity.getCriadoEm());
    }
}
