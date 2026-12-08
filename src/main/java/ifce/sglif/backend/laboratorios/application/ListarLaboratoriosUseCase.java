package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.LaboratorioResumo;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.PageResult;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListarLaboratoriosUseCase {

    private final LaboratorioRepository laboratorioRepository;
    private final CurrentActorProvider currentActorProvider;

    public ListarLaboratoriosUseCase(
            LaboratorioRepository laboratorioRepository,
            CurrentActorProvider currentActorProvider) {
        this.laboratorioRepository = laboratorioRepository;
        this.currentActorProvider = currentActorProvider;
    }

    @Transactional(readOnly = true)
    public PageResult<LaboratorioResumo> executar(
            String bloco,
            String curso,
            StatusLaboratorio status,
            String busca,
            int page,
            int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        Long idDocenteParaFlag = currentActorProvider.getCurrentActor()
                .filter(actor -> "DOCENTE".equals(actor.perfilAcesso()))
                .map(actor -> actor.idUsuario())
                .orElse(null);
        return laboratorioRepository.listarPaginado(bloco, curso, status, busca, idDocenteParaFlag, safePage, safeSize);
    }
}
