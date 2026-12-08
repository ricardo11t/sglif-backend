package ifce.sglif.backend.chamados.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.ChamadoDetalheView;
import ifce.sglif.backend.chamados.domain.ChamadoInteracao;
import ifce.sglif.backend.chamados.domain.ChamadoInteracaoRepository;
import ifce.sglif.backend.chamados.domain.ChamadoQueryPort;
import ifce.sglif.backend.chamados.domain.ChamadoRepository;
import ifce.sglif.backend.chamados.domain.TipoInteracaoChamado;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.ForbiddenDomainException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InteragirChamadoUseCase {

    private final ChamadoRepository chamadoRepository;
    private final ChamadoInteracaoRepository interacaoRepository;
    private final ChamadoQueryPort chamadoQueryPort;
    private final CurrentActorProvider currentActorProvider;
    private final Clock clock;

    public InteragirChamadoUseCase(
            ChamadoRepository chamadoRepository,
            ChamadoInteracaoRepository interacaoRepository,
            ChamadoQueryPort chamadoQueryPort,
            CurrentActorProvider currentActorProvider,
            Clock clock) {
        this.chamadoRepository = chamadoRepository;
        this.interacaoRepository = interacaoRepository;
        this.chamadoQueryPort = chamadoQueryPort;
        this.currentActorProvider = currentActorProvider;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "CHAMADO")
    public ChamadoAuditableResult solicitarInformacao(Long idChamado, String mensagem) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        Chamado chamado = chamadoRepository.buscarPorId(idChamado)
                .orElseThrow(() -> new ResourceNotFoundException("CHAMADO_NOT_FOUND", "Chamado não encontrado."));

        Instant agora = clock.instant();
        chamado.solicitarInformacao(agora);
        Chamado salvo = chamadoRepository.salvar(chamado);
        interacaoRepository.salvar(ChamadoInteracao.criar(
                salvo.getId(), actor.idUsuario(), TipoInteracaoChamado.SOLICITACAO_INFO, mensagem, agora));

        return buildResult(salvo, true, "SOLICITAR_INFORMACAO");
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "CHAMADO")
    public ChamadoAuditableResult responderInformacao(Long idChamado, String mensagem) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        Chamado chamado = chamadoRepository.buscarPorId(idChamado)
                .orElseThrow(() -> new ResourceNotFoundException("CHAMADO_NOT_FOUND", "Chamado não encontrado."));

        boolean ehAdmin = "ADMINISTRADOR".equalsIgnoreCase(actor.perfilAcesso());
        boolean ehSolicitante = actor.idUsuario().equals(chamado.getIdSolicitante());
        if (!ehSolicitante && !ehAdmin) {
            throw new ForbiddenDomainException(
                    "CHAMADO_RESPOSTA_NEGADA",
                    "Apenas o solicitante do chamado ou um administrador pode enviar esta resposta.");
        }

        Instant agora = clock.instant();
        chamado.responderInformacao(agora);
        Chamado salvo = chamadoRepository.salvar(chamado);
        interacaoRepository.salvar(ChamadoInteracao.criar(
                salvo.getId(), actor.idUsuario(), TipoInteracaoChamado.RESPOSTA_SOLICITANTE, mensagem, agora));

        boolean incluirInternos = "TECNICO".equalsIgnoreCase(actor.perfilAcesso()) || ehAdmin;
        return buildResult(salvo, incluirInternos, "RESPONDER_INFORMACAO");
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "CHAMADO")
    public ChamadoAuditableResult adicionarComentarioInterno(Long idChamado, String mensagem) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        Chamado chamado = chamadoRepository.buscarPorId(idChamado)
                .orElseThrow(() -> new ResourceNotFoundException("CHAMADO_NOT_FOUND", "Chamado não encontrado."));

        Instant agora = clock.instant();
        interacaoRepository.salvar(ChamadoInteracao.criar(
                chamado.getId(), actor.idUsuario(), TipoInteracaoChamado.COMENTARIO_INTERNO, mensagem, agora));

        return buildResult(chamado, true, "COMENTARIO_INTERNO");
    }

    private ChamadoAuditableResult buildResult(Chamado chamado, boolean incluirInternos, String operacao) {
        ChamadoDetalheView detalhe = chamadoQueryPort.buscarDetalhePorId(chamado.getId(), incluirInternos)
                .orElseThrow();
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", operacao);
        detalhes.put("protocolo", chamado.getProtocolo());
        detalhes.put("statusChamado", chamado.getStatusChamado().name());
        return new ChamadoAuditableResult(detalhe, AcaoAuditoria.UPDATE, detalhes);
    }
}
