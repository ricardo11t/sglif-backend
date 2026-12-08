package ifce.sglif.backend.chamados.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.ChamadoRepository;
import ifce.sglif.backend.chamados.domain.ProtocoloGeneratorPort;
import ifce.sglif.backend.chamados.domain.SolicitacaoAcessoQueryPort;
import ifce.sglif.backend.chamados.domain.SolicitacaoAcessoView;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort.LaboratorioInfo;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteRepository;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.application.SolicitacaoAcessoCriadaEvent;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ForbiddenDomainException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SolicitarAcessoLaboratorioUseCase {

    private final ChamadoRepository chamadoRepository;
    private final SolicitacaoAcessoQueryPort queryPort;
    private final ProtocoloGeneratorPort protocoloGenerator;
    private final LaboratorioAccessLookupPort laboratorioLookup;
    private final VinculoDocenteRepository vinculoDocenteRepository;
    private final CurrentActorProvider currentActorProvider;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public SolicitarAcessoLaboratorioUseCase(
            ChamadoRepository chamadoRepository,
            SolicitacaoAcessoQueryPort queryPort,
            ProtocoloGeneratorPort protocoloGenerator,
            LaboratorioAccessLookupPort laboratorioLookup,
            VinculoDocenteRepository vinculoDocenteRepository,
            CurrentActorProvider currentActorProvider,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.chamadoRepository = chamadoRepository;
        this.queryPort = queryPort;
        this.protocoloGenerator = protocoloGenerator;
        this.laboratorioLookup = laboratorioLookup;
        this.vinculoDocenteRepository = vinculoDocenteRepository;
        this.currentActorProvider = currentActorProvider;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.INSERT, entidade = "CHAMADO")
    public SolicitacaoAcessoAuditableResult executar(Command command) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        if (!"DOCENTE".equalsIgnoreCase(actor.perfilAcesso())) {
            throw new ForbiddenDomainException(
                    "APENAS_DOCENTE_SOLICITA_ACESSO",
                    "Apenas usuários com perfil DOCENTE podem solicitar acesso temporário a laboratórios.");
        }

        LaboratorioInfo lab = laboratorioLookup.buscarPorId(command.idLaboratorio())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "LABORATORIO_NOT_FOUND",
                        "Laboratório não encontrado."));
        if (!lab.isAtivo()) {
            throw new BusinessRuleException(
                    "LABORATORIO_INATIVO",
                    "Não é possível solicitar acesso a um laboratório inativo.");
        }

        LocalDate hoje = LocalDate.now(clock);
        if (vinculoDocenteRepository.existeVinculoVigenteOuFuturo(actor.idUsuario(), lab.id(), hoje)) {
            throw new BusinessRuleException(
                    "DOCENTE_JA_VINCULADO",
                    "Você já possui vínculo ativo ou em vigência neste laboratório.");
        }

        // UC04-E1: bloqueia pedido duplicado em andamento do mesmo docente para o mesmo laboratório
        Optional<String> protocoloAtivo = chamadoRepository.buscarProtocoloSolicitacaoAcessoAtiva(
                actor.idUsuario(), lab.id());
        if (protocoloAtivo.isPresent()) {
            throw new BusinessRuleException(
                    "SOLICITACAO_ACESSO_DUPLICADA",
                    Chamado.formatUc04E1(protocoloAtivo.get()));
        }

        Instant agora = clock.instant();
        String protocolo = protocoloGenerator.proximoProtocolo(hoje);

        Chamado novo = Chamado.abrirSolicitacaoAcesso(
                protocolo,
                actor.idUsuario(),
                lab.id(),
                command.periodoAcessoInicio(),
                command.periodoAcessoFim(),
                command.justificativa(),
                agora);
        Chamado salvo = chamadoRepository.salvar(novo);

        eventPublisher.publishEvent(new SolicitacaoAcessoCriadaEvent(
                salvo.getId(),
                salvo.getProtocolo(),
                salvo.getIdSolicitante(),
                salvo.getIdLabOrigem(),
                salvo.getPeriodoAcessoInicio(),
                salvo.getPeriodoAcessoFim()));

        SolicitacaoAcessoView view = queryPort.buscarPorId(salvo.getId()).orElseThrow();
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("protocolo", view.protocolo());
        detalhes.put("tipoChamado", "SOLICITACAO_ACESSO");
        detalhes.put("idLaboratorio", view.idLaboratorio());
        detalhes.put("periodoAcessoInicio", String.valueOf(view.periodoAcessoInicio()));
        detalhes.put("periodoAcessoFim", String.valueOf(view.periodoAcessoFim()));

        return new SolicitacaoAcessoAuditableResult(view, AcaoAuditoria.INSERT, detalhes);
    }

    public record Command(
            Long idLaboratorio,
            LocalDate periodoAcessoInicio,
            LocalDate periodoAcessoFim,
            String justificativa) {
    }
}
