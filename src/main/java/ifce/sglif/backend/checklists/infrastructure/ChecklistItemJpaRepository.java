package ifce.sglif.backend.checklists.infrastructure;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChecklistItemJpaRepository extends JpaRepository<ChecklistItemJpaEntity, Long> {

    List<ChecklistItemJpaEntity> findByIdChecklistOrderByIdAsc(Long idChecklist);
}
