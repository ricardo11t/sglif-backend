package ifce.sglif.backend.laboratorios.domain;

import java.util.List;
import java.util.Optional;

public interface VinculoDocenteRepository {

    VinculoDocente salvar(VinculoDocente vinculo);

    Optional<VinculoDocente> buscarPorId(Long idVinculo);

    Optional<VinculoDocenteView> buscarViewPorId(Long idVinculo);

    boolean existeVinculoAtivoSemDisciplina(Long idDocente, Long idLaboratorio, TipoVinculo tipoVinculo);

    List<VinculoDocente> buscarAtivosPorDisciplina(Long idDisciplina);

    List<VinculoDocenteView> listarPorLaboratorio(Long idLaboratorio, boolean somenteAtivos);
}
