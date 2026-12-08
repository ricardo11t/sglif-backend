package ifce.sglif.backend.auth.infrastructure;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TokenPrimeiroAcessoJpaRepository extends JpaRepository<TokenPrimeiroAcessoJpaEntity, Long> {

    @Query("""
            SELECT t FROM TokenPrimeiroAcessoJpaEntity t
            WHERE t.idUsuario = :idUsuario
              AND t.usadoEm IS NULL
              AND t.revogadoEm IS NULL
            ORDER BY t.criadoEm DESC
            LIMIT 1
            """)
    Optional<TokenPrimeiroAcessoJpaEntity> findLatestPendingByUsuario(@Param("idUsuario") Long idUsuario);

    @Modifying
    @Query("""
            UPDATE TokenPrimeiroAcessoJpaEntity t
            SET t.revogadoEm = :agora
            WHERE t.idUsuario = :idUsuario
              AND t.usadoEm IS NULL
              AND t.revogadoEm IS NULL
            """)
    int revokePendingByUsuario(@Param("idUsuario") Long idUsuario, @Param("agora") Instant agora);
}
