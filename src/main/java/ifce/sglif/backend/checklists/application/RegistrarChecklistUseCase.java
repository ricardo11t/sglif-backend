package ifce.sglif.backend.checklists.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.checklists.domain.ChecklistAfericao;
import ifce.sglif.backend.checklists.domain.ChecklistDetalheView;
import ifce.sglif.backend.checklists.domain.ChecklistItem;
import ifce.sglif.backend.checklists.domain.ChecklistRepository;
import ifce.sglif.backend.checklists.domain.StatusItemChecklist;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort.LaboratorioInfo;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrarChecklistUseCase {

    private final ChecklistRepository checklistRepository;
    private final EquipamentoAtivoRepository equipamentoRepository;
    private final LaboratorioAccessLookupPort laboratorioLookup;
    private final CurrentActorProvider currentActorProvider;
    private final Clock clock;

    public RegistrarChecklistUseCase(
            ChecklistRepository checklistRepository,
            EquipamentoAtivoRepository equipamentoRepository,
            LaboratorioAccessLookupPort laboratorioLookup,
            CurrentActorProvider currentActorProvider,
            Clock clock) {
        this.checklistRepository = checklistRepository;
        this.equipamentoRepository = equipamentoRepository;
        this.laboratorioLookup = laboratorioLookup;
        this.currentActorProvider = currentActorProvider;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.INSERT, entidade = "CHECKLIST_AFERICAO")
    public ChecklistAuditableResult executar(Command command) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();

        LaboratorioInfo lab = laboratorioLookup.buscarPorId(command.idLaboratorio())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "LABORATORIO_NOT_FOUND",
                        "Laboratório não encontrado."));
        if (!lab.isAtivo()) {
            throw new BusinessRuleException(
                    "LABORATORIO_INATIVO",
                    "Não é possível registrar checklist para um laboratório inativo.");
        }

        List<ChecklistItem> domainItens = command.itens() == null
                ? List.of()
                : command.itens().stream()
                        .map(i -> ChecklistItem.criar(i.idEquipamento(), i.statusAvaliado(), i.observacaoTecnica()))
                        .toList();

        Instant agora = clock.instant();
        ChecklistAfericao checklist = ChecklistAfericao.criar(
                lab.id(),
                actor.idUsuario(),
                agora,
                command.observacoesGerais(),
                domainItens);

        List<Long> eqIds = checklist.getItens().stream().map(ChecklistItem::getIdEquipamento).toList();
        Map<Long, EquipamentoAtivo> equipamentosPorId = equipamentoRepository.buscarTodosPorIds(eqIds).stream()
                .collect(Collectors.toMap(EquipamentoAtivo::getId, Function.identity()));

        List<EquipamentoAtivo> equipamentosAtualizados = new ArrayList<>();
        for (ChecklistItem item : checklist.getItens()) {
            EquipamentoAtivo eq = equipamentosPorId.get(item.getIdEquipamento());
            if (eq == null) {
                throw new ResourceNotFoundException(
                        "EQUIPAMENTO_NOT_FOUND",
                        "Equipamento " + item.getIdEquipamento() + " não encontrado.");
            }
            if (!eq.getIdLaboratorio().equals(lab.id())) {
                throw new BusinessRuleException(
                        "EQUIPAMENTO_OUTRO_LABORATORIO",
                        "O equipamento " + eq.getId() + " não pertence ao laboratório selecionado.");
            }
            if (!eq.podeSerAvaliadoEmChecklist()) {
                throw new BusinessRuleException(
                        "EQUIPAMENTO_NAO_AVALIAVEL",
                        "O equipamento " + eq.getId() + " encontra-se em " + eq.getStatusOperacional()
                                + " e não pode ser alterado pelo checklist.");
            }
            if (item.getStatusAvaliado() == StatusItemChecklist.OPERACIONAL) {
                eq.marcarOperacional(agora);
                equipamentosAtualizados.add(eq);
            } else if (item.getStatusAvaliado() == StatusItemChecklist.COM_DEFEITO) {
                eq.marcarComDefeito(agora);
                equipamentosAtualizados.add(eq);
            }
        }

        if (!equipamentosAtualizados.isEmpty()) {
            equipamentoRepository.salvarTodos(equipamentosAtualizados);
        }

        ChecklistAfericao salvo = checklistRepository.salvar(checklist);
        ChecklistDetalheView detalhe = checklistRepository.buscarDetalhePorId(salvo.getId()).orElseThrow();

        int quantidadeFalhas = salvo.contarDefeitos();
        List<Long> defeitoIds = salvo.itensComDefeito().stream()
                .map(ChecklistItem::getIdEquipamento)
                .toList();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("idLaboratorio", lab.id());
        detalhes.put("totalItens", salvo.getItens().size());
        detalhes.put("operacionais", salvo.contarOperacionais());
        detalhes.put("comDefeito", quantidadeFalhas);
        detalhes.put("ausentes", salvo.contarAusentes());

        return new ChecklistAuditableResult(
                detalhe,
                quantidadeFalhas,
                salvo.gerarMensagemPopUpFalhas(),
                defeitoIds,
                detalhes);
    }

    public record ItemCommand(
            Long idEquipamento,
            StatusItemChecklist statusAvaliado,
            String observacaoTecnica) {
    }

    public record Command(
            Long idLaboratorio,
            String observacoesGerais,
            List<ItemCommand> itens) {
    }
}
