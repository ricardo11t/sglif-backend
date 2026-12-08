package ifce.sglif.backend.ordensservico.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.ChamadoRepository;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.chamados.domain.TipoChamado;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
import ifce.sglif.backend.ordensservico.domain.OrdemServico;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoDetalheView;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoQueryPort;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoRepository;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceConflictException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import ifce.sglif.backend.usuarios.domain.TecnicoAtivoLookupPort;
import ifce.sglif.backend.usuarios.domain.TecnicoAtivoLookupPort.TecnicoCadastroStatus;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AbrirOrdemServicoUseCase {

    private final OrdemServicoRepository ordemServicoRepository;
    private final OrdemServicoQueryPort ordemServicoQueryPort;
    private final ChamadoRepository chamadoRepository;
    private final EquipamentoAtivoRepository equipamentoRepository;
    private final TecnicoAtivoLookupPort tecnicoLookup;
    private final CurrentActorProvider currentActorProvider;
    private final Clock clock;

    public AbrirOrdemServicoUseCase(
            OrdemServicoRepository ordemServicoRepository,
            OrdemServicoQueryPort ordemServicoQueryPort,
            ChamadoRepository chamadoRepository,
            EquipamentoAtivoRepository equipamentoRepository,
            TecnicoAtivoLookupPort tecnicoLookup,
            CurrentActorProvider currentActorProvider,
            Clock clock) {
        this.ordemServicoRepository = ordemServicoRepository;
        this.ordemServicoQueryPort = ordemServicoQueryPort;
        this.chamadoRepository = chamadoRepository;
        this.equipamentoRepository = equipamentoRepository;
        this.tecnicoLookup = tecnicoLookup;
        this.currentActorProvider = currentActorProvider;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.INSERT, entidade = "ORDEM_SERVICO")
    public OrdemServicoAuditableResult executar(Command command) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();

        Chamado chamado = chamadoRepository.buscarPorId(command.idChamado())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CHAMADO_NOT_FOUND",
                        "Chamado não encontrado."));

        if (chamado.getTipoChamado() != TipoChamado.MANUTENCAO) {
            throw new BusinessRuleException(
                    "CHAMADO_NAO_MANUTENCAO",
                    "Apenas chamados do tipo MANUTENCAO permitem abertura de Ordem de Serviço.");
        }
        if (chamado.getStatusChamado() != StatusChamado.EM_ATENDIMENTO) {
            throw new BusinessRuleException(
                    "CHAMADO_NAO_TRIADO",
                    "O chamado precisa estar triado (EM_ATENDIMENTO) antes de abrir a Ordem de Serviço.");
        }
        if (ordemServicoRepository.existePorChamadoId(chamado.getId())) {
            throw new ResourceConflictException(
                    "ORDEM_SERVICO_JA_EXISTENTE",
                    "Já existe uma Ordem de Serviço vinculada ao chamado " + chamado.getProtocolo() + ".");
        }

        Long tecnicoId = command.idTecnico() != null
                ? command.idTecnico()
                : (chamado.getIdTecnicoAtribuido() != null ? chamado.getIdTecnicoAtribuido() : actor.idUsuario());

        TecnicoCadastroStatus tecnico = tecnicoLookup.buscarPorId(tecnicoId)
                .orElseThrow(() -> new BusinessRuleException(
                        "TECNICO_INVALIDO",
                        "Técnico responsável pela Ordem de Serviço não foi encontrado."));
        if (!tecnico.podeAtuarComoTecnico()) {
            throw new BusinessRuleException(
                    "TECNICO_INVALIDO",
                    "O técnico selecionado não está ativo ou não possui perfil técnico.");
        }

        Instant agora = clock.instant();
        if (chamado.getIdEquipamento() != null) {
            EquipamentoAtivo equipamento = equipamentoRepository.buscarPorId(chamado.getIdEquipamento())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "EQUIPAMENTO_NOT_FOUND",
                            "Equipamento vinculado ao chamado não encontrado."));
            if (equipamento.getStatusOperacional() != StatusOperacionalEquipamento.EM_MANUTENCAO) {
                equipamento.iniciarManutencao(agora);
                equipamentoRepository.salvar(equipamento);
            }
        }

        OrdemServico novaOs = OrdemServico.abrir(chamado.getId(), tecnico.id(), agora);
        OrdemServico salva = ordemServicoRepository.salvar(novaOs);

        OrdemServicoDetalheView detalhe = ordemServicoQueryPort
                .buscarDetalhePorId(salva.getId(), agora)
                .orElseThrow();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("idChamado", chamado.getId());
        detalhes.put("protocoloChamado", chamado.getProtocolo());
        detalhes.put("idTecnico", tecnico.id());
        if (chamado.getIdEquipamento() != null) {
            detalhes.put("idEquipamento", chamado.getIdEquipamento());
        }

        return new OrdemServicoAuditableResult(detalhe, AcaoAuditoria.INSERT, detalhes);
    }

    public record Command(Long idChamado, Long idTecnico) {
    }
}
