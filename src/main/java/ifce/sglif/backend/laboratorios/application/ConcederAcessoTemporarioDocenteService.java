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
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Concedes time-bounded temporary access (UC04) in docente_laboratorio upon administrative approval.
 */
@Service
public class ConcederAcessoTemporarioDocenteService {

    private final LaboratorioRepository laboratorioRepository;
    private final VinculoDocenteRepository vinculoDocenteRepository;
    private final DocenteAtivoLookupPort docenteAtivoLookupPort;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public ConcederAcessoTemporarioDocenteService(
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
    public VinculoAuditableResult conceder(
            Long idDocente,
            Long idLaboratorio,
            LocalDate dataInicioAcesso,
            LocalDate dataFimAcesso) {
        Laboratorio lab = laboratorioRepository.buscarPorId(idLaboratorio)
                .orElseThrow(() -> new ResourceNotFoundException("LAB_NOT_FOUND", "Laboratório não encontrado."));

        if (!lab.estaAtivo()) {
            throw new BusinessRuleException(
                    "LAB_INACTIVE",
                    "Não é possível conceder acesso temporário para um laboratório inativo.");
        }

        DocenteCadastroStatus docente = docenteAtivoLookupPort.buscarPorId(idDocente)
                .filter(DocenteCadastroStatus::podeSerVinculado)
                .orElseThrow(() -> new BusinessRuleException(
                        "DOCENTE_INELIGIBLE",
                        "Não é possível vincular: O docente selecionado possui restrições no cadastro"));

        Instant agora = Instant.now(clock);
        LocalDate hoje = LocalDate.now(clock);

        Optional<VinculoDocente> existenteOpt = vinculoDocenteRepository
                .buscarSolicitacaoTemporariaAtiva(docente.id(), lab.getId());
        if (existenteOpt.isPresent()) {
            VinculoDocente existente = existenteOpt.get();
            if (existente.estaExpiradoEm(hoje)) {
                // RNF-04: soft-revoke expired temporary access before renewing under partial unique index
                existente.revogar(agora);
                vinculoDocenteRepository.salvar(existente);
            } else {
                throw new ResourceConflictException(
                        "VINCULO_TEMPORARIO_VIGENTE",
                        "O docente já possui um vínculo temporário ativo para este laboratório.");
            }
        }

        VinculoDocente novo = VinculoDocente.criar(
                docente.id(),
                lab.getId(),
                null,
                TipoVinculo.SOLICITACAO_TEMPORARIA,
                dataInicioAcesso,
                dataFimAcesso,
                agora);
        VinculoDocente salvo = vinculoDocenteRepository.salvar(novo);

        eventPublisher.publishEvent(new DocenteVinculadoEvent(
                salvo.getId(),
                docente.id(),
                lab.getId(),
                lab.getNomeIdentificacao(),
                salvo.getTipoVinculo().name()));

        VinculoDocenteView view = vinculoDocenteRepository.buscarViewPorId(salvo.getId())
                .orElseThrow(() -> new IllegalStateException("Vínculo temporário recém-salvo não encontrado."));

        return new VinculoAuditableResult(
                view,
                AcaoAuditoria.INSERT,
                Map.of(
                        "idLaboratorio", lab.getId(),
                        "idDocente", docente.id(),
                        "tipoVinculo", salvo.getTipoVinculo().name(),
                        "dataInicioAcesso", String.valueOf(dataInicioAcesso),
                        "dataFimAcesso", String.valueOf(dataFimAcesso)));
    }
}
