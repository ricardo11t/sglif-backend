package ifce.sglif.backend.chamados.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.ChamadoDetalheView;
import ifce.sglif.backend.chamados.domain.ChamadoQueryPort;
import ifce.sglif.backend.chamados.domain.ChamadoRepository;
import ifce.sglif.backend.chamados.domain.ProtocoloGeneratorPort;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort.LaboratorioInfo;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.ChamadoAbertoComDocenteEvent;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import ifce.sglif.backend.usuarios.domain.DocenteAtivoLookupPort;
import ifce.sglif.backend.usuarios.domain.DocenteAtivoLookupPort.DocenteCadastroStatus;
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
public class AbrirChamadoManutencaoUseCase {

    private final ChamadoRepository chamadoRepository;
    private final ChamadoQueryPort chamadoQueryPort;
    private final ProtocoloGeneratorPort protocoloGenerator;
    private final LaboratorioAccessLookupPort laboratorioLookup;
    private final EquipamentoAtivoRepository equipamentoRepository;
    private final DocenteAtivoLookupPort docenteLookup;
    private final CurrentActorProvider currentActorProvider;
    private final ApplicationEventPublisher eventPublisher;
    private final Clock clock;

    public AbrirChamadoManutencaoUseCase(
            ChamadoRepository chamadoRepository,
            ChamadoQueryPort chamadoQueryPort,
            ProtocoloGeneratorPort protocoloGenerator,
            LaboratorioAccessLookupPort laboratorioLookup,
            EquipamentoAtivoRepository equipamentoRepository,
            DocenteAtivoLookupPort docenteLookup,
            CurrentActorProvider currentActorProvider,
            ApplicationEventPublisher eventPublisher,
            Clock clock) {
        this.chamadoRepository = chamadoRepository;
        this.chamadoQueryPort = chamadoQueryPort;
        this.protocoloGenerator = protocoloGenerator;
        this.laboratorioLookup = laboratorioLookup;
        this.equipamentoRepository = equipamentoRepository;
        this.docenteLookup = docenteLookup;
        this.currentActorProvider = currentActorProvider;
        this.eventPublisher = eventPublisher;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.INSERT, entidade = "CHAMADO")
    public ChamadoAuditableResult executar(Command command) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        boolean solicitanteEhAluno = "ALUNO".equalsIgnoreCase(actor.perfilAcesso());

        LaboratorioInfo lab = laboratorioLookup.buscarPorId(command.idLabOrigem())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "LABORATORIO_NOT_FOUND",
                        "Laboratório não encontrado."));
        if (!lab.isAtivo()) {
            throw new BusinessRuleException(
                    "LABORATORIO_INATIVO",
                    "Não é possível abrir chamado para um laboratório inativo.");
        }

        if (solicitanteEhAluno && command.idDocentePresente() == null) {
            throw new BusinessRuleException(
                    "DOCENTE_PRESENTE_OBRIGATORIO",
                    Chamado.MSG_UC11_E1_DOCENTE_OBRIGATORIO);
        }

        if (command.idDocentePresente() != null) {
            DocenteCadastroStatus docente = docenteLookup.buscarPorId(command.idDocentePresente())
                    .orElseThrow(() -> new BusinessRuleException(
                            "DOCENTE_PRESENTE_INVALIDO",
                            "O docente presente informado não foi encontrado."));
            if (!docente.podeSerVinculado()) {
                throw new BusinessRuleException(
                        "DOCENTE_PRESENTE_INVALIDO",
                        "O docente selecionado encontra-se inativo ou não possui perfil DOCENTE.");
            }
        }

        if (command.idEquipamento() != null) {
            EquipamentoAtivo eq = equipamentoRepository.buscarPorId(command.idEquipamento())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "EQUIPAMENTO_NOT_FOUND",
                            "Equipamento não encontrado."));
            if (!eq.getIdLaboratorio().equals(lab.id())) {
                throw new BusinessRuleException(
                        "EQUIPAMENTO_OUTRO_LABORATORIO",
                        "O equipamento selecionado não pertence ao laboratório informado.");
            }
            if (eq.getStatusOperacional() == StatusOperacionalEquipamento.INATIVO) {
                throw new BusinessRuleException(
                        "EQUIPAMENTO_INATIVO",
                        "Equipamento baixado (INATIVO) não pode receber novos chamados.");
            }

            Optional<String> protocoloAtivo = chamadoRepository.buscarProtocoloAtivoPorEquipamento(eq.getId());
            if (eq.getStatusOperacional() == StatusOperacionalEquipamento.EM_MANUTENCAO
                    || eq.getStatusOperacional() == StatusOperacionalEquipamento.EM_TRANSFERENCIA
                    || protocoloAtivo.isPresent()) {
                throw new BusinessRuleException(
                        "EQUIPAMENTO_CHAMADO_ATIVO",
                        Chamado.formatUc11E2(protocoloAtivo.orElse("EM_ANDAMENTO")));
            }
        }

        Instant agora = clock.instant();
        String protocolo = protocoloGenerator.proximoProtocolo(LocalDate.now(clock));

        Chamado novo = Chamado.abrirManutencaoManual(
                protocolo,
                actor.idUsuario(),
                solicitanteEhAluno,
                command.idDocentePresente(),
                lab.id(),
                command.idEquipamento(),
                command.categoriaProblema(),
                command.descricaoJustificativa(),
                agora);

        Chamado salvo = chamadoRepository.salvar(novo);

        if (salvo.getIdDocentePresente() != null) {
            eventPublisher.publishEvent(new ChamadoAbertoComDocenteEvent(
                    salvo.getId(),
                    salvo.getProtocolo(),
                    salvo.getIdDocentePresente(),
                    salvo.getIdSolicitante(),
                    salvo.getIdLabOrigem()));
        }

        boolean equipeTecnica = "ADMINISTRADOR".equalsIgnoreCase(actor.perfilAcesso())
                || "TECNICO".equalsIgnoreCase(actor.perfilAcesso());
        ChamadoDetalheView detalhe = chamadoQueryPort.buscarDetalhePorId(salvo.getId(), equipeTecnica)
                .orElseThrow();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("protocolo", salvo.getProtocolo());
        detalhes.put("tipoChamado", salvo.getTipoChamado().name());
        detalhes.put("categoriaProblema", salvo.getCategoriaProblema().name());
        detalhes.put("idLabOrigem", salvo.getIdLabOrigem());
        if (salvo.getIdEquipamento() != null) {
            detalhes.put("idEquipamento", salvo.getIdEquipamento());
        }
        if (salvo.getIdDocentePresente() != null) {
            detalhes.put("idDocentePresente", salvo.getIdDocentePresente());
        }

        return new ChamadoAuditableResult(detalhe, AcaoAuditoria.INSERT, detalhes);
    }

    public record Command(
            Long idLabOrigem,
            Long idEquipamento,
            Long idDocentePresente,
            CategoriaProblema categoriaProblema,
            String descricaoJustificativa) {
    }
}
