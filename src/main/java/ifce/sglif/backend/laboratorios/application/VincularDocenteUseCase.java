package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.TipoVinculo;
import ifce.sglif.backend.laboratorios.domain.VinculoDocente;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteRepository;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteView;
import ifce.sglif.backend.shared.application.DocenteVinculadoEvent;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceConflictException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import ifce.sglif.backend.usuarios.domain.DocenteAtivoLookupPort;
import ifce.sglif.backend.usuarios.domain.DocenteAtivoLookupPort.DocenteCadastroStatus;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VincularDocenteUseCase {

    private static final String DOCENTE_RESTRICAO_MSG =
            "Não é possível vincular: O docente selecionado possui restrições no cadastro";

    private final LaboratorioRepository laboratorioRepository;
    private final VinculoDocenteRepository vinculoDocenteRepository;
    private final DocenteAtivoLookupPort docenteAtivoLookupPort;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public VincularDocenteUseCase(
            LaboratorioRepository laboratorioRepository,
            VinculoDocenteRepository vinculoDocenteRepository,
            DocenteAtivoLookupPort docenteAtivoLookupPort,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.laboratorioRepository = laboratorioRepository;
        this.vinculoDocenteRepository = vinculoDocenteRepository;
        this.docenteAtivoLookupPort = docenteAtivoLookupPort;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.INSERT, entidade = "DOCENTE_LABORATORIO")
    public VinculoAuditableResult executar(Long idLaboratorio, Command command) {
        Laboratorio lab = laboratorioRepository.buscarPorId(idLaboratorio)
                .orElseThrow(() -> new ResourceNotFoundException("LAB_NOT_FOUND", "Laboratório não encontrado."));

        if (!lab.estaAtivo()) {
            throw new BusinessRuleException(
                    "LAB_INACTIVE",
                    "Não é possível vincular docente a um laboratório inativo.");
        }
        if (command.tipoVinculo() == TipoVinculo.DISCIPLINA) {
            throw new BusinessRuleException(
                    "INVALID_VINCULO_TYPE",
                    "Vínculos do tipo DISCIPLINA devem ser criados pelo cadastro de disciplinas.");
        }

        DocenteCadastroStatus docente = docenteAtivoLookupPort.buscarPorId(command.idDocente())
                .filter(DocenteCadastroStatus::podeSerVinculado)
                .orElseThrow(() -> new BusinessRuleException("DOCENTE_INELIGIBLE", DOCENTE_RESTRICAO_MSG));

        if (vinculoDocenteRepository.existeVinculoAtivoSemDisciplina(
                docente.id(), idLaboratorio, command.tipoVinculo())) {
            throw new ResourceConflictException(
                    "VINCULO_DUPLICADO",
                    "O docente já possui vínculo ativo deste tipo neste laboratório.");
        }

        VinculoDocente vinculo = VinculoDocente.criar(
                docente.id(),
                lab.getId(),
                null,
                command.tipoVinculo(),
                command.dataInicioAcesso(),
                command.dataFimAcesso(),
                Instant.now(clock));

        VinculoDocente salvo = vinculoDocenteRepository.salvar(vinculo);

        eventPublisher.publishEvent(new DocenteVinculadoEvent(
                salvo.getId(),
                docente.id(),
                lab.getId(),
                lab.getNomeIdentificacao(),
                salvo.getTipoVinculo().name()));

        VinculoDocenteView view = vinculoDocenteRepository.buscarViewPorId(salvo.getId())
                .orElseThrow(() -> new IllegalStateException("Vínculo recém-salvo não encontrado."));

        return new VinculoAuditableResult(
                view,
                AcaoAuditoria.INSERT,
                Map.of(
                        "idDocente", docente.id(),
                        "idLaboratorio", lab.getId(),
                        "tipoVinculo", salvo.getTipoVinculo().name()));
    }

    public record Command(
            Long idDocente,
            TipoVinculo tipoVinculo,
            LocalDate dataInicioAcesso,
            LocalDate dataFimAcesso) {
    }
}
