package ifce.sglif.backend.ordensservico.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.chamados.application.ChamadoOperacionalService;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.ChamadoRepository;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
import ifce.sglif.backend.ordensservico.domain.BaixaPeca;
import ifce.sglif.backend.ordensservico.domain.BaixaPecaRepository;
import ifce.sglif.backend.ordensservico.domain.OrdemServico;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoDetalheView;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoPausa;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoQueryPort;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoRepository;
import ifce.sglif.backend.ordensservico.domain.PecaEstoque;
import ifce.sglif.backend.ordensservico.domain.PecaEstoqueRepository;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.application.OrdemServicoAguardandoPecaEvent;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GerenciarOrdemServicoUseCase {

    private final OrdemServicoRepository ordemServicoRepository;
    private final OrdemServicoQueryPort ordemServicoQueryPort;
    private final PecaEstoqueRepository pecaEstoqueRepository;
    private final BaixaPecaRepository baixaPecaRepository;
    private final ChamadoOperacionalService chamadoOperacionalService;
    private final ChamadoRepository chamadoRepository;
    private final EquipamentoAtivoRepository equipamentoRepository;
    private final CurrentActorProvider currentActorProvider;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public GerenciarOrdemServicoUseCase(
            OrdemServicoRepository ordemServicoRepository,
            OrdemServicoQueryPort ordemServicoQueryPort,
            PecaEstoqueRepository pecaEstoqueRepository,
            BaixaPecaRepository baixaPecaRepository,
            ChamadoOperacionalService chamadoOperacionalService,
            ChamadoRepository chamadoRepository,
            EquipamentoAtivoRepository equipamentoRepository,
            CurrentActorProvider currentActorProvider,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.ordemServicoRepository = ordemServicoRepository;
        this.ordemServicoQueryPort = ordemServicoQueryPort;
        this.pecaEstoqueRepository = pecaEstoqueRepository;
        this.baixaPecaRepository = baixaPecaRepository;
        this.chamadoOperacionalService = chamadoOperacionalService;
        this.chamadoRepository = chamadoRepository;
        this.equipamentoRepository = equipamentoRepository;
        this.currentActorProvider = currentActorProvider;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "ORDEM_SERVICO")
    public OrdemServicoAuditableResult registrarDiagnostico(Long idOs, String diagnosticoTecnico) {
        OrdemServico os = requireOrdemServico(idOs);
        Instant agora = clock.instant();
        os.atualizarDiagnostico(diagnosticoTecnico, agora);
        OrdemServico salva = ordemServicoRepository.salvar(os);

        OrdemServicoDetalheView detalhe = requireDetalhe(salva.getId(), agora);
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "REGISTRAR_DIAGNOSTICO");
        detalhes.put("protocoloChamado", detalhe.protocoloChamado());
        return new OrdemServicoAuditableResult(detalhe, AcaoAuditoria.UPDATE, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "ORDEM_SERVICO")
    public OrdemServicoAuditableResult pausarPorFaltaDePeca(Long idOs, String motivo) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        OrdemServico os = requireOrdemServico(idOs);
        Instant agora = clock.instant();

        OrdemServicoPausa pausa = os.pausarParaAguardarPeca(motivo, agora);
        ordemServicoRepository.salvar(os);
        ordemServicoRepository.salvarPausa(pausa);

        String protocolo = chamadoRepository.buscarPorId(os.getIdChamado())
                .map(Chamado::getProtocolo)
                .orElse("#" + os.getIdChamado());

        eventPublisher.publishEvent(new OrdemServicoAguardandoPecaEvent(
                os.getId(),
                os.getIdChamado(),
                protocolo,
                actor.idUsuario(),
                pausa.getMotivo()));

        OrdemServicoDetalheView detalhe = requireDetalhe(os.getId(), agora);
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "PAUSAR_AGUARDANDO_PECA");
        detalhes.put("protocoloChamado", detalhe.protocoloChamado());
        detalhes.put("motivo", pausa.getMotivo());
        return new OrdemServicoAuditableResult(detalhe, AcaoAuditoria.UPDATE, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "ORDEM_SERVICO")
    public OrdemServicoAuditableResult retomarReparo(Long idOs) {
        OrdemServico os = requireOrdemServico(idOs);
        Instant agora = clock.instant();

        long segundosPausados = os.retomarReparo(agora);
        ordemServicoRepository.salvar(os);

        ordemServicoRepository.buscarPausaEmAbertoPorOs(os.getId())
                .map(pausa -> pausa.fechar(agora))
                .ifPresent(ordemServicoRepository::salvarPausa);

        OrdemServicoDetalheView detalhe = requireDetalhe(os.getId(), agora);
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "RETOMAR_REPARO");
        detalhes.put("protocoloChamado", detalhe.protocoloChamado());
        detalhes.put("deltaPausaSegundos", segundosPausados);
        detalhes.put("tempoPausadoTotalSegundos", os.getTempoPausadoSegundos());
        return new OrdemServicoAuditableResult(detalhe, AcaoAuditoria.UPDATE, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.INSERT, entidade = "BAIXA_PECA")
    public BaixaPecaAuditableResult registrarBaixaPeca(Long idOs, BaixaPecaCommand command) {
        OrdemServico os = requireOrdemServico(idOs);
        os.garantirAbertaParaBaixaPeca();

        Instant agora = clock.instant();
        int quantidade = command.quantidade() != null ? command.quantidade() : 0;
        if (quantidade < 1) {
            throw new BusinessRuleException("QUANTIDADE_BAIXA_INVALIDA", "A quantidade da baixa deve ser no mínimo 1.");
        }

        String descricaoFinal;
        Long idPecaFinal = null;
        if (command.idPeca() != null) {
            PecaEstoque peca = pecaEstoqueRepository.buscarPorId(command.idPeca())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "PECA_NOT_FOUND",
                            "Peça de estoque não encontrada."));
            if (!peca.isAtivo()) {
                throw new BusinessRuleException(
                        "PECA_INATIVA",
                        "A peça selecionada encontra-se inativa no catálogo.");
            }
            boolean debitado = pecaEstoqueRepository.debitarSaldoAtomico(peca.getId(), quantidade, agora);
            if (!debitado) {
                throw new BusinessRuleException(
                        "ESTOQUE_INSUFICIENTE",
                        "Saldo insuficiente no estoque para a peça '"
                                + peca.getNomeDescricao()
                                + "'. Pause a OS em AGUARDANDO_PECA para solicitar reposição.");
            }
            idPecaFinal = peca.getId();
            descricaoFinal = peca.getNomeDescricao();
        } else {
            descricaoFinal = command.descricaoPeca();
        }

        BaixaPeca baixa = BaixaPeca.registrar(os.getId(), idPecaFinal, descricaoFinal, quantidade, agora);
        BaixaPeca baixaSalva = baixaPecaRepository.salvar(baixa);

        OrdemServicoDetalheView detalhe = requireDetalhe(os.getId(), agora);
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("idOs", os.getId());
        detalhes.put("protocoloChamado", detalhe.protocoloChamado());
        if (idPecaFinal != null) {
            detalhes.put("idPeca", idPecaFinal);
        }
        detalhes.put("descricaoPeca", baixaSalva.getDescricaoPeca());
        detalhes.put("quantidade", baixaSalva.getQuantidade());

        return new BaixaPecaAuditableResult(baixaSalva.getId(), detalhe, AcaoAuditoria.INSERT, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "ORDEM_SERVICO")
    public OrdemServicoAuditableResult encerrarOrdemServico(Long idOs, String diagnosticoOpcional) {
        OrdemServico os = requireOrdemServico(idOs);
        Instant agora = clock.instant();

        os.encerrar(diagnosticoOpcional, agora);
        OrdemServico salva = ordemServicoRepository.salvar(os);

        Chamado chamadoConcluido = chamadoOperacionalService.concluirChamadoPorOrdemServico(salva.getIdChamado());

        if (chamadoConcluido.getIdEquipamento() != null) {
            EquipamentoAtivo equipamento = equipamentoRepository.buscarPorId(chamadoConcluido.getIdEquipamento())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "EQUIPAMENTO_NOT_FOUND",
                            "Equipamento vinculado não encontrado."));
            if (equipamento.getStatusOperacional() == StatusOperacionalEquipamento.EM_MANUTENCAO
                    || equipamento.getStatusOperacional() == StatusOperacionalEquipamento.COM_DEFEITO) {
                equipamento.concluirManutencao(agora);
                equipamentoRepository.salvar(equipamento);
            }
        }

        OrdemServicoDetalheView detalhe = requireDetalhe(salva.getId(), agora);
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "ENCERRAR_ORDEM_SERVICO");
        detalhes.put("protocoloChamado", detalhe.protocoloChamado());
        detalhes.put("statusReparo", salva.getStatusReparo().name());
        detalhes.put("tempoPausadoSegundos", salva.getTempoPausadoSegundos());
        detalhes.put("tempoLiquidoReparoSegundos", salva.calcularTempoLiquidoReparoSegundos(agora));
        return new OrdemServicoAuditableResult(detalhe, AcaoAuditoria.UPDATE, detalhes);
    }

    private OrdemServico requireOrdemServico(Long idOs) {
        return ordemServicoRepository.buscarPorId(idOs)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "ORDEM_SERVICO_NOT_FOUND",
                        "Ordem de Serviço não encontrada."));
    }

    private OrdemServicoDetalheView requireDetalhe(Long idOs, Instant agora) {
        return ordemServicoQueryPort.buscarDetalhePorId(idOs, agora).orElseThrow();
    }

    public record BaixaPecaCommand(
            Long idPeca,
            String descricaoPeca,
            Integer quantidade) {
    }
}
