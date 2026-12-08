package ifce.sglif.backend.laboratorios.domain;

import ifce.sglif.backend.shared.domain.PageResult;
import java.util.Optional;

public interface LaboratorioRepository {

    Laboratorio salvar(Laboratorio laboratorio);

    Optional<Laboratorio> buscarPorId(Long id);

    Optional<Laboratorio> buscarAtivoPorBlocoESala(String bloco, String sala);

    Optional<Laboratorio> buscarAtivoPorBlocoESalaOutroId(String bloco, String sala, Long idIgnorado);

    PageResult<LaboratorioResumo> listarPaginado(
            String bloco,
            String curso,
            StatusLaboratorio status,
            String busca,
            Long idDocenteParaFlag,
            int page,
            int size);

    boolean docentePossuiVinculoAtivo(Long idLaboratorio, Long idDocente);
}
