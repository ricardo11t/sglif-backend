package ifce.sglif.backend.auth.infrastructure;

import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenJpaRepository extends JpaRepository<RefreshTokenJpaEntity, Long> {

    Optional<RefreshTokenJpaEntity> findByTokenHash(String tokenHash);

    @Modifying(flushAutomatically = true)
    @Query("""
            UPDATE RefreshTokenJpaEntity r
            SET r.revogadoEm = :agora
            WHERE r.idUsuario = :idUsuario
              AND r.revogadoEm IS NULL
            """)
    int revogarTodosAtivosDoUsuario(@Param("idUsuario") Long idUsuario, @Param("agora") Instant agora);
}
