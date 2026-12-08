package ifce.sglif.backend.laboratorios.domain;

import ifce.sglif.backend.shared.domain.PageResult;
import java.util.Optional;

public interface DisciplinaRepository {

    Disciplina salvar(Disciplina disciplina);

    Optional<Disciplina> buscarPorId(Long id);

    Optional<DisciplinaView> buscarViewPorId(Long id);

    boolean existeOferta(String codigo, String periodoLetivo, Long idDocente, Long idLaboratorio);

    PageResult<DisciplinaView> listarPaginado(
            Long idLaboratorio,
            Long idDocente,
            Boolean ativo,
            String busca,
            int page,
            int size);
}
