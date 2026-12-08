package ifce.sglif.backend.chamados.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.ChamadoRepository;
import ifce.sglif.backend.chamados.domain.SolicitacaoAcessoQueryPort;
import ifce.sglif.backend.chamados.domain.SolicitacaoAcessoView;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.chamados.domain.TipoChamado;
import ifce.sglif.backend.laboratorios.application.ConcederAcessoTemporarioDocenteService;
import ifce.sglif.backend.laboratorios.application.VinculoAuditableResult;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.application.SolicitacaoAcessoDecididaEvent;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ForbiddenDomainException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DecidirSolicitacaoAcessoUseCase {

    private final ChamadoRepository chamadoRepository;
    private final SolicitacaoAcessoQueryPort queryPort;
    private final ConcederAcessoTemporarioDocenteService concederAcessoTemporarioService;
    private final CurrentActorProvider currentActorProvider;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public DecidirSolicitacaoAcessoUseCase(
            ChamadoRepository chamadoRepository,
            SolicitacaoAcessoQueryPort queryPort,
            ConcederAcessoTemporarioDocenteService concederAcessoTemporarioService,
            CurrentActorProvider currentActorProvider,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.chamadoRepository = chamadoRepository;
        this.queryPort = queryPort;
        this.concederAcessoTemporarioService = concederAcessoTemporarioService;
        this.currentActorProvider = currentActorProvider;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "CHAMADO")
    public SolicitacaoAcessoAuditableResult aprovar(Long idChamado) {
        Chamado chamado = requireSolicitacaoAcesso(idChamado);
        Instant agora = clock.instant();

        chamado.aprovarSolicitacaoAcesso(agora);
        VinculoAuditableResult vinculoResult = concederAcessoTemporarioService.conceder(
                chamado.getIdSolicitante(),
                chamado.getIdLabOrigem(),
                chamado.getPeriodoAcessoInicio(),
                chamado.getPeriodoAcessoFim());

        Chamado salvo = chamadoRepository.salvar(chamado);
        eventPublisher.publishEvent(new SolicitacaoAcessoDecididaEvent(
                salvo.getId(),
                salvo.getProtocolo(),
                salvo.getIdSolicitante(),
                salvo.getIdLabOrigem(),
                true,
                null));

        SolicitacaoAcessoView view = queryPort.buscarPorId(salvo.getId()).orElseThrow();
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "APROVAR_SOLICITACAO_ACESSO");
        detalhes.put("protocolo", view.protocolo());
        detalhes.put("idVinculoCriado", vinculoResult.vinculo().id());
        detalhes.put("idLaboratorio", view.idLaboratorio());

        return new SolicitacaoAcessoAuditableResult(view, AcaoAuditoria.UPDATE, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "CHAMADO")
    public SolicitacaoAcessoAuditableResult indeferir(Long idChamado, String motivo) {
        Chamado chamado = requireSolicitacaoAcesso(idChamado);
        Instant agora = clock.instant();

        chamado.indeferirSolicitacaoAcesso(motivo, agora);
        Chamado salvo = chamadoRepository.salvar(chamado);

        eventPublisher.publishEvent(new SolicitacaoAcessoDecididaEvent(
                salvo.getId(),
                salvo.getProtocolo(),
                salvo.getIdSolicitante(),
                salvo.getIdLabOrigem(),
                false,
                salvo.getMotivoCancelamento()));

        SolicitacaoAcessoView view = queryPort.buscarPorId(salvo.getId()).orElseThrow();
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "INDEFERIR_SOLICITACAO_ACESSO");
        detalhes.put("protocolo", view.protocolo());
        detalhes.put("motivo", salvo.getMotivoCancelamento());

        return new SolicitacaoAcessoAuditableResult(view, AcaoAuditoria.UPDATE, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "CHAMADO")
    public SolicitacaoAcessoAuditableResult cancelar(Long idChamado, String motivo) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        Chamado chamado = requireSolicitacaoAcesso(idChamado);

        boolean ehAdmin = "ADMINISTRADOR".equalsIgnoreCase(actor.perfilAcesso());
        boolean ehSolicitante = actor.idUsuario().equals(chamado.getIdSolicitante());
        if (!ehAdmin && (!ehSolicitante || chamado.getStatusChamado() != StatusChamado.ABERTO)) {
            throw new ForbiddenDomainException(
                    "SOLICITACAO_CANCELAMENTO_NEGADO",
                    "Você só pode cancelar suas próprias solicitações enquanto estiverem em ABERTO.");
        }

        chamado.cancelar(motivo, clock.instant());
        Chamado salvo = chamadoRepository.salvar(chamado);

        SolicitacaoAcessoView view = queryPort.buscarPorId(salvo.getId()).orElseThrow();
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "CANCELAR_SOLICITACAO_ACESSO");
        detalhes.put("protocolo", view.protocolo());
        detalhes.put("motivoCancelamento", salvo.getMotivoCancelamento());

        return new SolicitacaoAcessoAuditableResult(view, AcaoAuditoria.UPDATE, detalhes);
    }

    private Chamado requireSolicitacaoAcesso(Long idChamado) {
        Chamado chamado = chamadoRepository.buscarPorId(idChamado)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "SOLICITACAO_NOT_FOUND",
                        "Solicitação de acesso não encontrada."));
        if (chamado.getTipoChamado() != TipoChamado.SOLICITACAO_ACESSO) {
            throw new BusinessRuleException(
                    "CHAMADO_NAO_SOLICITACAO_ACESSO",
                    "O chamado informado não é uma solicitação de acesso a laboratório.");
        }
        return chamado;
    }
}
