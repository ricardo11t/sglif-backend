package ifce.sglif.backend.ordensservico.infrastructure;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrdemServicoPausaJpaRepository extends JpaRepository<OrdemServicoPausaJpaEntity, Long> {

    Optional<OrdemServicoPausaJpaEntity> findFirstByIdOsAndFimPausaIsNullOrderByInicioPausaDesc(Long idOs);
}
