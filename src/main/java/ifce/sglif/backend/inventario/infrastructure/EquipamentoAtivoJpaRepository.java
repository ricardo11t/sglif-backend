package ifce.sglif.backend.inventario.infrastructure;

import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipamentoAtivoJpaRepository extends JpaRepository<EquipamentoAtivoJpaEntity, Long> {

    boolean existsByNumeroPatrimonio(String numeroPatrimonio);

    boolean existsByNumeroPatrimonioAndIdNot(String numeroPatrimonio, Long idIgnorado);

    List<EquipamentoAtivoJpaEntity> findByIdIn(Collection<Long> ids);

    List<EquipamentoAtivoJpaEntity> findByIdLaboratorioAndStatusOperacionalNotOrderByCategoriaAscIdAsc(
            Long idLaboratorio,
            StatusOperacionalEquipamento statusExcluido);
}
