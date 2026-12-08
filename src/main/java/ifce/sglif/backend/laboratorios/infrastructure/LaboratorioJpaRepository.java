package ifce.sglif.backend.laboratorios.infrastructure;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface LaboratorioJpaRepository extends JpaRepository<LaboratorioJpaEntity, Long> {

    @Query("""
            SELECT l FROM LaboratorioJpaEntity l
            WHERE UPPER(TRIM(l.bloco)) = UPPER(TRIM(:bloco))
              AND UPPER(TRIM(l.sala)) = UPPER(TRIM(:sala))
              AND l.statusLaboratorio = ifce.sglif.backend.laboratorios.domain.StatusLaboratorio.ATIVO
            """)
    Optional<LaboratorioJpaEntity> findAtivoByBlocoAndSala(
            @Param("bloco") String bloco,
            @Param("sala") String sala);

    @Query("""
            SELECT l FROM LaboratorioJpaEntity l
            WHERE UPPER(TRIM(l.bloco)) = UPPER(TRIM(:bloco))
              AND UPPER(TRIM(l.sala)) = UPPER(TRIM(:sala))
              AND l.statusLaboratorio = ifce.sglif.backend.laboratorios.domain.StatusLaboratorio.ATIVO
              AND l.id <> :idIgnorado
            """)
    Optional<LaboratorioJpaEntity> findAtivoByBlocoAndSalaAndIdNot(
            @Param("bloco") String bloco,
            @Param("sala") String sala,
            @Param("idIgnorado") Long idIgnorado);
}
