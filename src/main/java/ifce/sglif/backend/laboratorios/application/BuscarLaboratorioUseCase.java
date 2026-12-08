package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.LaboratorioResumo;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BuscarLaboratorioUseCase {

    private final LaboratorioRepository laboratorioRepository;
    private final CurrentActorProvider currentActorProvider;

    public BuscarLaboratorioUseCase(
            LaboratorioRepository laboratorioRepository,
            CurrentActorProvider currentActorProvider) {
        this.laboratorioRepository = laboratorioRepository;
        this.currentActorProvider = currentActorProvider;
    }

    @Transactional(readOnly = true)
    public LaboratorioResumo executar(Long idLaboratorio) {
        Laboratorio lab = laboratorioRepository.buscarPorId(idLaboratorio)
                .orElseThrow(() -> new ResourceNotFoundException("LAB_NOT_FOUND", "Laboratório não encontrado."));

        boolean vinculado = currentActorProvider.getCurrentActor()
                .filter(actor -> "DOCENTE".equals(actor.perfilAcesso()))
                .map(actor -> laboratorioRepository.docentePossuiVinculoAtivo(lab.getId(), actor.idUsuario()))
                .orElse(false);

        return LaboratorioResumo.from(lab, vinculado);
    }
}
