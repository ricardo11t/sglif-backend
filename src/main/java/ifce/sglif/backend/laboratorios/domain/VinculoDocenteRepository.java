package ifce.sglif.backend.laboratorios.domain;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface VinculoDocenteRepository {

    VinculoDocente salvar(VinculoDocente vinculo);

    Optional<VinculoDocente> buscarPorId(Long idVinculo);

    Optional<VinculoDocenteView> buscarViewPorId(Long idVinculo);

    boolean existeVinculoAtivoSemDisciplina(Long idDocente, Long idLaboratorio, TipoVinculo tipoVinculo);

    boolean existeVinculoVigenteOuFuturo(Long idDocente, Long idLaboratorio, LocalDate hoje);

    Optional<VinculoDocente> buscarSolicitacaoTemporariaAtiva(Long idDocente, Long idLaboratorio);

    List<VinculoDocente> buscarAtivosPorDisciplina(Long idDisciplina);

    List<VinculoDocenteView> listarPorLaboratorio(Long idLaboratorio, boolean somenteAtivos);
}
