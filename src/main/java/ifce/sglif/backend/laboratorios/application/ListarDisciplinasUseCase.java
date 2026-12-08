package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.laboratorios.domain.DisciplinaRepository;
import ifce.sglif.backend.laboratorios.domain.DisciplinaView;
import ifce.sglif.backend.shared.domain.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListarDisciplinasUseCase {

    private final DisciplinaRepository disciplinaRepository;

    public ListarDisciplinasUseCase(DisciplinaRepository disciplinaRepository) {
        this.disciplinaRepository = disciplinaRepository;
    }

    @Transactional(readOnly = true)
    public PageResult<DisciplinaView> executar(
            Long idLaboratorio,
            Long idDocente,
            Boolean ativo,
            String busca,
            int page,
            int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return disciplinaRepository.listarPaginado(idLaboratorio, idDocente, ativo, busca, safePage, safeSize);
    }
}
