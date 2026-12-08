package ifce.sglif.backend.usuarios.infrastructure;

import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.StatusConta;
import java.util.Collection;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioJpaRepository extends JpaRepository<UsuarioJpaEntity, Long> {

    @Query("""
            SELECT u FROM UsuarioJpaEntity u
            WHERE LOWER(TRIM(u.emailInstitucional)) = LOWER(TRIM(:login))
               OR u.matriculaSiape = TRIM(:login)
            """)
    Optional<UsuarioJpaEntity> findByEmailOrMatricula(@Param("login") String login);

    @Query("""
            SELECT COUNT(u) > 0 FROM UsuarioJpaEntity u
            WHERE LOWER(TRIM(u.emailInstitucional)) = LOWER(TRIM(:email))
            """)
    boolean existsByEmailNormalized(@Param("email") String email);

    @Query("""
            SELECT COUNT(u) > 0 FROM UsuarioJpaEntity u
            WHERE LOWER(TRIM(u.emailInstitucional)) = LOWER(TRIM(:email))
              AND u.id <> :idIgnorado
            """)
    boolean existsByEmailNormalizedAndIdNot(@Param("email") String email, @Param("idIgnorado") Long idIgnorado);

    boolean existsByMatriculaSiape(String matriculaSiape);

    boolean existsByMatriculaSiapeAndIdNot(String matriculaSiape, Long idIgnorado);

    @Query("""
            SELECT LOWER(TRIM(u.emailInstitucional)) FROM UsuarioJpaEntity u
            WHERE LOWER(TRIM(u.emailInstitucional)) IN :emails
            """)
    Set<String> findExistingEmailsNormalized(@Param("emails") Collection<String> emails);

    @Query("""
            SELECT u.matriculaSiape FROM UsuarioJpaEntity u
            WHERE u.matriculaSiape IN :matriculas
            """)
    Set<String> findExistingMatriculas(@Param("matriculas") Collection<String> matriculas);

    boolean existsByPerfilAcessoAndStatusConta(PerfilAcesso perfilAcesso, StatusConta statusConta);
}
