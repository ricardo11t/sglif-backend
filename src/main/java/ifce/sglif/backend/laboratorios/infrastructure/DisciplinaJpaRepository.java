package ifce.sglif.backend.laboratorios.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DisciplinaJpaRepository extends JpaRepository<DisciplinaJpaEntity, Long> {

    boolean existsByCodigoAndPeriodoLetivoAndIdDocenteAndIdLaboratorio(
            String codigo,
            String periodoLetivo,
            Long idDocente,
            Long idLaboratorio);
}
