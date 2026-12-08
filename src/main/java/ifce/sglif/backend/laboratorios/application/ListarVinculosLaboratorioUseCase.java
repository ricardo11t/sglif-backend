package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteRepository;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteView;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListarVinculosLaboratorioUseCase {

    private final LaboratorioRepository laboratorioRepository;
    private final VinculoDocenteRepository vinculoDocenteRepository;

    public ListarVinculosLaboratorioUseCase(
            LaboratorioRepository laboratorioRepository,
            VinculoDocenteRepository vinculoDocenteRepository) {
        this.laboratorioRepository = laboratorioRepository;
        this.vinculoDocenteRepository = vinculoDocenteRepository;
    }

    @Transactional(readOnly = true)
    public List<VinculoDocenteView> executar(Long idLaboratorio, boolean somenteAtivos) {
        if (laboratorioRepository.buscarPorId(idLaboratorio).isEmpty()) {
            throw new ResourceNotFoundException("LAB_NOT_FOUND", "Laboratório não encontrado.");
        }
        return vinculoDocenteRepository.listarPorLaboratorio(idLaboratorio, somenteAtivos);
    }
}
