package ifce.sglif.backend.ordensservico.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

public interface PecaEstoqueJpaRepository extends JpaRepository<PecaEstoqueJpaEntity, Long> {

    boolean existsByCodigoSkuIgnoreCase(String codigoSku);
}
