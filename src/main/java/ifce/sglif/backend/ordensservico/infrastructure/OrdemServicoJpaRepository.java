package ifce.sglif.backend.ordensservico.infrastructure;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OrdemServicoJpaRepository extends JpaRepository<OrdemServicoJpaEntity, Long> {

    Optional<OrdemServicoJpaEntity> findByIdChamado(Long idChamado);

    boolean existsByIdChamado(Long idChamado);
}
