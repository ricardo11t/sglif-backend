package ifce.sglif.backend.chamados.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.ChamadoDetalheView;
import ifce.sglif.backend.chamados.domain.ChamadoQueryPort;
import ifce.sglif.backend.chamados.domain.ChamadoRepository;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.chamados.domain.TipoChamado;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ForbiddenDomainException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CancelarChamadoUseCase {

    private final ChamadoRepository chamadoRepository;
    private final ChamadoQueryPort chamadoQueryPort;
    private final CurrentActorProvider currentActorProvider;
    private final Clock clock;

    public CancelarChamadoUseCase(
            ChamadoRepository chamadoRepository,
            ChamadoQueryPort chamadoQueryPort,
            CurrentActorProvider currentActorProvider,
            Clock clock) {
        this.chamadoRepository = chamadoRepository;
        this.chamadoQueryPort = chamadoQueryPort;
        this.currentActorProvider = currentActorProvider;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "CHAMADO")
    public ChamadoAuditableResult executar(Long idChamado, String motivoCancelamento) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        Chamado chamado = chamadoRepository.buscarPorId(idChamado)
                .orElseThrow(() -> new ResourceNotFoundException("CHAMADO_NOT_FOUND", "Chamado não encontrado."));

        if (chamado.getTipoChamado() == TipoChamado.MOVIMENTACAO) {
            throw new BusinessRuleException(
                    "CHAMADO_MOVIMENTACAO_FLUXO_PROPRIO",
                    "Movimentações devem ser canceladas pela central de movimentações do inventário.");
        }

        boolean ehEquipeTecnica = "ADMINISTRADOR".equalsIgnoreCase(actor.perfilAcesso())
                || "TECNICO".equalsIgnoreCase(actor.perfilAcesso());
        boolean ehSolicitante = actor.idUsuario().equals(chamado.getIdSolicitante());

        if (!ehEquipeTecnica) {
            if (!ehSolicitante || chamado.getStatusChamado() != StatusChamado.ABERTO) {
                throw new ForbiddenDomainException(
                        "CHAMADO_CANCELAMENTO_NEGADO",
                        "Você só pode cancelar chamados próprios enquanto estiverem em ABERTO.");
            }
        }

        if (chamadoRepository.possuiOrdemServicoVinculada(idChamado)) {
            throw new BusinessRuleException(
                    "CHAMADO_POSSUI_OS",
                    "Chamado com Ordem de Serviço vinculada não pode ser cancelado.");
        }

        chamado.cancelar(motivoCancelamento, clock.instant());
        Chamado salvo = chamadoRepository.salvar(chamado);

        ChamadoDetalheView detalhe = chamadoQueryPort.buscarDetalhePorId(salvo.getId(), ehEquipeTecnica)
                .orElseThrow();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "CANCELAR_CHAMADO");
        detalhes.put("protocolo", salvo.getProtocolo());
        detalhes.put("motivoCancelamento", salvo.getMotivoCancelamento());

        return new ChamadoAuditableResult(detalhe, AcaoAuditoria.UPDATE, detalhes);
    }
}
