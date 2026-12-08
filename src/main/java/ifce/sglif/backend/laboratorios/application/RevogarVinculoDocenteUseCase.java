package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.laboratorios.domain.VinculoDocente;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteRepository;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteView;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RevogarVinculoDocenteUseCase {

    private final VinculoDocenteRepository vinculoDocenteRepository;
    private final Clock clock;

    public RevogarVinculoDocenteUseCase(VinculoDocenteRepository vinculoDocenteRepository, Clock clock) {
        this.vinculoDocenteRepository = vinculoDocenteRepository;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.SOFT_DELETE, entidade = "DOCENTE_LABORATORIO")
    public VinculoAuditableResult executar(Long idLaboratorio, Long idVinculo) {
        VinculoDocente vinculo = vinculoDocenteRepository.buscarPorId(idVinculo)
                .filter(v -> v.getIdLaboratorio().equals(idLaboratorio))
                .orElseThrow(() -> new ResourceNotFoundException("VINCULO_NOT_FOUND", "Vínculo não encontrado."));

        vinculo.revogar(Instant.now(clock));
        vinculoDocenteRepository.salvar(vinculo);

        VinculoDocenteView view = vinculoDocenteRepository.buscarViewPorId(idVinculo)
                .orElseThrow(() -> new IllegalStateException("Vínculo revogado não encontrado."));

        return new VinculoAuditableResult(
                view,
                AcaoAuditoria.SOFT_DELETE,
                Map.of("idLaboratorio", idLaboratorio, "idDocente", vinculo.getIdDocente()));
    }
}
