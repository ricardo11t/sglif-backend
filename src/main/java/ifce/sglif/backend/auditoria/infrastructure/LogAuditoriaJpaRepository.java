package ifce.sglif.backend.auditoria.infrastructure;

import org.springframework.data.repository.Repository;

public interface LogAuditoriaJpaRepository extends Repository<LogAuditoriaJpaEntity, Long> {

    LogAuditoriaJpaEntity save(LogAuditoriaJpaEntity entity);
}
