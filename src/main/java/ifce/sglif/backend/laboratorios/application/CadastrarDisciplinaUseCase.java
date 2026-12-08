package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.laboratorios.domain.Disciplina;
import ifce.sglif.backend.laboratorios.domain.DisciplinaRepository;
import ifce.sglif.backend.laboratorios.domain.DisciplinaView;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.TipoVinculo;
import ifce.sglif.backend.laboratorios.domain.VinculoDocente;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteRepository;
import ifce.sglif.backend.shared.application.DocenteVinculadoEvent;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceConflictException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import ifce.sglif.backend.usuarios.domain.DocenteAtivoLookupPort;
import ifce.sglif.backend.usuarios.domain.DocenteAtivoLookupPort.DocenteCadastroStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CadastrarDisciplinaUseCase {

    private static final String DOCENTE_RESTRICAO_MSG =
            "Não é possível vincular: O docente selecionado possui restrições no cadastro";

    private final DisciplinaRepository disciplinaRepository;
    private final LaboratorioRepository laboratorioRepository;
    private final VinculoDocenteRepository vinculoDocenteRepository;
    private final DocenteAtivoLookupPort docenteAtivoLookupPort;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public CadastrarDisciplinaUseCase(
            DisciplinaRepository disciplinaRepository,
            LaboratorioRepository laboratorioRepository,
            VinculoDocenteRepository vinculoDocenteRepository,
            DocenteAtivoLookupPort docenteAtivoLookupPort,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.disciplinaRepository = disciplinaRepository;
        this.laboratorioRepository = laboratorioRepository;
        this.vinculoDocenteRepository = vinculoDocenteRepository;
        this.docenteAtivoLookupPort = docenteAtivoLookupPort;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.INSERT, entidade = "DISCIPLINA")
    public DisciplinaAuditableResult executar(Command command) {
        Laboratorio lab = laboratorioRepository.buscarPorId(command.idLaboratorio())
                .orElseThrow(() -> new ResourceNotFoundException("LAB_NOT_FOUND", "Laboratório não encontrado."));

        if (!lab.estaAtivo()) {
            throw new BusinessRuleException(
                    "LAB_INACTIVE",
                    "Não é possível vincular disciplina a um laboratório inativo.");
        }

        DocenteCadastroStatus docente = docenteAtivoLookupPort.buscarPorId(command.idDocente())
                .filter(DocenteCadastroStatus::podeSerVinculado)
                .orElseThrow(() -> new BusinessRuleException("DOCENTE_INELIGIBLE", DOCENTE_RESTRICAO_MSG));

        Instant agora = Instant.now(clock);
        Disciplina disciplina = Disciplina.criar(
                command.codigo(),
                command.nome(),
                command.periodoLetivo(),
                docente.id(),
                lab.getId(),
                agora);

        if (disciplinaRepository.existeOferta(
                disciplina.getCodigo(),
                disciplina.getPeriodoLetivo(),
                docente.id(),
                lab.getId())) {
            throw new ResourceConflictException(
                    "DISCIPLINA_DUPLICADA",
                    "Já existe oferta desta disciplina para o mesmo docente e laboratório neste período.");
        }

        Disciplina disciplinaSalva = disciplinaRepository.salvar(disciplina);

        VinculoDocente vinculoAutomatico = VinculoDocente.criar(
                docente.id(),
                lab.getId(),
                disciplinaSalva.getId(),
                TipoVinculo.DISCIPLINA,
                null,
                null,
                agora);
        VinculoDocente vinculoSalvo = vinculoDocenteRepository.salvar(vinculoAutomatico);

        eventPublisher.publishEvent(new DocenteVinculadoEvent(
                vinculoSalvo.getId(),
                docente.id(),
                lab.getId(),
                lab.getNomeIdentificacao(),
                TipoVinculo.DISCIPLINA.name()));

        DisciplinaView view = disciplinaRepository.buscarViewPorId(disciplinaSalva.getId())
                .orElseThrow(() -> new IllegalStateException("Disciplina recém-salva não encontrada."));

        return new DisciplinaAuditableResult(
                view,
                AcaoAuditoria.INSERT,
                Map.of(
                        "codigo", disciplinaSalva.getCodigo(),
                        "periodoLetivo", disciplinaSalva.getPeriodoLetivo(),
                        "idDocente", docente.id(),
                        "idLaboratorio", lab.getId(),
                        "idVinculoAutomatico", vinculoSalvo.getId()));
    }

    public record Command(
            String codigo,
            String nome,
            String periodoLetivo,
            Long idDocente,
            Long idLaboratorio) {
    }
}
