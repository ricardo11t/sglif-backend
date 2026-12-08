package ifce.sglif.backend.chamados.infrastructure;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChamadoInteracaoJpaRepository extends JpaRepository<ChamadoInteracaoJpaEntity, Long> {
}
