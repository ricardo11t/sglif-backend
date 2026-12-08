package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.laboratorios.domain.Disciplina;
import ifce.sglif.backend.laboratorios.domain.DisciplinaRepository;
import ifce.sglif.backend.laboratorios.domain.DisciplinaView;
import ifce.sglif.backend.laboratorios.domain.VinculoDocente;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteRepository;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EncerrarDisciplinaUseCase {

    private final DisciplinaRepository disciplinaRepository;
    private final VinculoDocenteRepository vinculoDocenteRepository;
    private final Clock clock;

    public EncerrarDisciplinaUseCase(
            DisciplinaRepository disciplinaRepository,
            VinculoDocenteRepository vinculoDocenteRepository,
            Clock clock) {
        this.disciplinaRepository = disciplinaRepository;
        this.vinculoDocenteRepository = vinculoDocenteRepository;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.SOFT_DELETE, entidade = "DISCIPLINA")
    public DisciplinaAuditableResult executar(Long idDisciplina) {
        Disciplina disciplina = disciplinaRepository.buscarPorId(idDisciplina)
                .orElseThrow(() -> new ResourceNotFoundException("DISCIPLINA_NOT_FOUND", "Disciplina não encontrada."));

        disciplina.encerrar();
        disciplinaRepository.salvar(disciplina);

        Instant agora = Instant.now(clock);
        List<VinculoDocente> vinculosAtivos = vinculoDocenteRepository.buscarAtivosPorDisciplina(idDisciplina);
        for (VinculoDocente vinculo : vinculosAtivos) {
            vinculo.revogar(agora);
            vinculoDocenteRepository.salvar(vinculo);
        }

        DisciplinaView view = disciplinaRepository.buscarViewPorId(idDisciplina)
                .orElseThrow(() -> new IllegalStateException("Disciplina encerrada não encontrada."));

        return new DisciplinaAuditableResult(
                view,
                AcaoAuditoria.SOFT_DELETE,
                Map.of("vinculosRevogados", vinculosAtivos.size()));
    }
}
