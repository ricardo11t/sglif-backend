package ifce.sglif.backend.inventario.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.chamados.application.ChamadoOperacionalService;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.MovimentacaoQueryPort;
import ifce.sglif.backend.inventario.domain.MovimentacaoView;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort.LaboratorioInfo;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.PageResult;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MovimentacaoAtivoService {

    private final EquipamentoAtivoRepository equipamentoRepository;
    private final MovimentacaoQueryPort movimentacaoQueryPort;
    private final LaboratorioAccessLookupPort laboratorioLookup;
    private final ChamadoOperacionalService chamadoOperacionalService;
    private final CurrentActorProvider currentActorProvider;
    private final Clock clock;

    public MovimentacaoAtivoService(
            EquipamentoAtivoRepository equipamentoRepository,
            MovimentacaoQueryPort movimentacaoQueryPort,
            LaboratorioAccessLookupPort laboratorioLookup,
            ChamadoOperacionalService chamadoOperacionalService,
            CurrentActorProvider currentActorProvider,
            Clock clock) {
        this.equipamentoRepository = equipamentoRepository;
        this.movimentacaoQueryPort = movimentacaoQueryPort;
        this.laboratorioLookup = laboratorioLookup;
        this.chamadoOperacionalService = chamadoOperacionalService;
        this.currentActorProvider = currentActorProvider;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "EQUIPAMENTO_ATIVO")
    public MovimentacaoAuditableResult solicitarMovimentacao(SolicitarCommand command) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();

        EquipamentoAtivo equipamento = equipamentoRepository.buscarPorId(command.idEquipamento())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "EQUIPAMENTO_NOT_FOUND",
                        "Equipamento não encontrado."));

        LaboratorioInfo destino = laboratorioLookup.buscarPorId(command.idLaboratorioDestino())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "LABORATORIO_NOT_FOUND",
                        "Laboratório de destino não encontrado."));

        boolean possuiOsAberta = equipamentoRepository.possuiOrdemServicoAberta(equipamento.getId());
        Long labOrigemId = equipamento.getIdLaboratorio();

        equipamento.iniciarTransferencia(
                destino.id(),
                destino.statusLaboratorio(),
                possuiOsAberta,
                clock.instant());
        equipamentoRepository.salvar(equipamento);

        Chamado chamado = chamadoOperacionalService.abrirMovimentacao(
                actor.idUsuario(),
                labOrigemId,
                destino.id(),
                equipamento.getId(),
                command.justificativa());

        MovimentacaoView view = movimentacaoQueryPort.buscarPorChamadoId(chamado.getId())
                .orElseThrow();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "SOLICITAR_MOVIMENTACAO");
        detalhes.put("idChamado", chamado.getId());
        detalhes.put("protocolo", chamado.getProtocolo());
        detalhes.put("idLabOrigem", labOrigemId);
        detalhes.put("idLabDestino", destino.id());

        return new MovimentacaoAuditableResult(equipamento.getId(), view, AcaoAuditoria.UPDATE, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "EQUIPAMENTO_ATIVO")
    public MovimentacaoAuditableResult confirmarRecebimento(Long chamadoId) {
        currentActorProvider.requireCurrentActor();

        Chamado chamado = chamadoOperacionalService.concluirMovimentacao(chamadoId);

        LaboratorioInfo destino = laboratorioLookup.buscarPorId(chamado.getIdLabDestino())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "LABORATORIO_NOT_FOUND",
                        "Laboratório de destino não encontrado."));
        if (destino.isInativo()) {
            throw new BusinessRuleException(
                    "LABORATORIO_DESTINO_INATIVO",
                    EquipamentoAtivo.MSG_UC06_E1_DESTINO_INATIVO);
        }

        EquipamentoAtivo equipamento = equipamentoRepository.buscarPorId(chamado.getIdEquipamento())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "EQUIPAMENTO_NOT_FOUND",
                        "Equipamento vinculado à movimentação não encontrado."));

        equipamento.concluirTransferencia(destino.id(), clock.instant());
        equipamentoRepository.salvar(equipamento);

        MovimentacaoView view = movimentacaoQueryPort.buscarPorChamadoId(chamado.getId())
                .orElseThrow();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "CONFIRMAR_MOVIMENTACAO");
        detalhes.put("idChamado", chamado.getId());
        detalhes.put("protocolo", chamado.getProtocolo());
        detalhes.put("idLabOrigem", chamado.getIdLabOrigem());
        detalhes.put("idLabDestino", destino.id());

        return new MovimentacaoAuditableResult(equipamento.getId(), view, AcaoAuditoria.UPDATE, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "CHAMADO")
    public MovimentacaoAuditableResult cancelarMovimentacao(Long chamadoId, String motivoCancelamento) {
        currentActorProvider.requireCurrentActor();

        Chamado chamado = chamadoOperacionalService.cancelarMovimentacao(chamadoId, motivoCancelamento);

        EquipamentoAtivo equipamento = equipamentoRepository.buscarPorId(chamado.getIdEquipamento())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "EQUIPAMENTO_NOT_FOUND",
                        "Equipamento vinculado à movimentação não encontrado."));

        equipamento.cancelarTransferencia(clock.instant());
        equipamentoRepository.salvar(equipamento);

        MovimentacaoView view = movimentacaoQueryPort.buscarPorChamadoId(chamado.getId())
                .orElseThrow();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "CANCELAR_MOVIMENTACAO");
        detalhes.put("idEquipamento", equipamento.getId());
        detalhes.put("protocolo", chamado.getProtocolo());
        detalhes.put("motivoCancelamento", chamado.getMotivoCancelamento());

        return new MovimentacaoAuditableResult(chamado.getId(), view, AcaoAuditoria.UPDATE, detalhes);
    }

    @Transactional(readOnly = true)
    public PageResult<MovimentacaoView> listarMovimentacoes(
            StatusChamado statusChamado,
            Long idLabOrigem,
            Long idLabDestino,
            Long idEquipamento,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.clamp(size, 1, 200);
        return movimentacaoQueryPort.listarPaginado(
                statusChamado,
                idLabOrigem,
                idLabDestino,
                idEquipamento,
                safePage,
                safeSize);
    }

    public record SolicitarCommand(
            Long idEquipamento,
            Long idLaboratorioDestino,
            String justificativa) {
    }
}
