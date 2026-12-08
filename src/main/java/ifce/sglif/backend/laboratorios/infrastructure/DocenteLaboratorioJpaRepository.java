package ifce.sglif.backend.laboratorios.infrastructure;

import ifce.sglif.backend.laboratorios.domain.TipoVinculo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DocenteLaboratorioJpaRepository extends JpaRepository<DocenteLaboratorioJpaEntity, Long> {

    boolean existsByIdLaboratorioAndIdDocenteAndAtivoTrue(Long idLaboratorio, Long idDocente);

    boolean existsByIdDocenteAndIdLaboratorioAndTipoVinculoAndIdDisciplinaIsNullAndAtivoTrue(
            Long idDocente,
            Long idLaboratorio,
            TipoVinculo tipoVinculo);

    Optional<DocenteLaboratorioJpaEntity> findFirstByIdDocenteAndIdLaboratorioAndTipoVinculoAndIdDisciplinaIsNullAndAtivoTrue(
            Long idDocente,
            Long idLaboratorio,
            TipoVinculo tipoVinculo);

    List<DocenteLaboratorioJpaEntity> findByIdDisciplinaAndAtivoTrue(Long idDisciplina);
}
