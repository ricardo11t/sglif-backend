package ifce.sglif.backend.checklists.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.chamados.application.ChamadoOperacionalService;
import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.checklists.application.GeracaoChamadosChecklistResult.ChamadoGeradoResumo;
import ifce.sglif.backend.checklists.domain.ChecklistAfericao;
import ifce.sglif.backend.checklists.domain.ChecklistItem;
import ifce.sglif.backend.checklists.domain.ChecklistRepository;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GerarChamadosChecklistUseCase {

    private final ChecklistRepository checklistRepository;
    private final EquipamentoAtivoRepository equipamentoRepository;
    private final ChamadoOperacionalService chamadoOperacionalService;
    private final CurrentActorProvider currentActorProvider;

    public GerarChamadosChecklistUseCase(
            ChecklistRepository checklistRepository,
            EquipamentoAtivoRepository equipamentoRepository,
            ChamadoOperacionalService chamadoOperacionalService,
            CurrentActorProvider currentActorProvider) {
        this.checklistRepository = checklistRepository;
        this.equipamentoRepository = equipamentoRepository;
        this.chamadoOperacionalService = chamadoOperacionalService;
        this.currentActorProvider = currentActorProvider;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "CHECKLIST_AFERICAO")
    public GeracaoChamadosChecklistResult executar(Long checklistId, Command command) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();

        ChecklistAfericao checklist = checklistRepository.buscarPorId(checklistId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CHECKLIST_NOT_FOUND",
                        "Checklist de aferição não encontrado."));

        Map<Long, ChecklistItem> defeituososPorEquipamento = checklist.itensComDefeito().stream()
                .collect(Collectors.toMap(
                        ChecklistItem::getIdEquipamento,
                        Function.identity(),
                        (a, b) -> a,
                        LinkedHashMap::new));

        if (defeituososPorEquipamento.isEmpty()) {
            throw new BusinessRuleException(
                    "CHECKLIST_SEM_DEFEITOS",
                    "Este checklist não possui equipamentos marcados com defeito.");
        }

        List<ChecklistItem> itensAlvo = resolverItensAlvo(command, defeituososPorEquipamento);
        List<Long> eqIds = itensAlvo.stream().map(ChecklistItem::getIdEquipamento).toList();
        Map<Long, EquipamentoAtivo> equipamentosPorId = equipamentoRepository.buscarTodosPorIds(eqIds).stream()
                .collect(Collectors.toMap(EquipamentoAtivo::getId, Function.identity()));

        CategoriaProblema categoriaEfetiva = command != null && command.categoriaProblema() != null
                ? command.categoriaProblema()
                : CategoriaProblema.HARDWARE;

        List<ChamadoGeradoResumo> criados = new ArrayList<>();
        List<Long> ignoradosJaAbertos = new ArrayList<>();

        for (ChecklistItem item : itensAlvo) {
            Long idEq = item.getIdEquipamento();
            if (chamadoOperacionalService.existeManutencaoAbertaParaEquipamento(idEq)) {
                ignoradosJaAbertos.add(idEq);
                continue;
            }
            EquipamentoAtivo eq = equipamentosPorId.get(idEq);
            String identificacao = resolverIdentificacao(eq, idEq);
            String descricao = construirDescricao(checklist.getId(), identificacao, item.getObservacaoTecnica());

            Chamado chamado = chamadoOperacionalService.abrirManutencaoChecklist(
                    actor.idUsuario(),
                    checklist.getIdLaboratorio(),
                    idEq,
                    categoriaEfetiva,
                    descricao);

            criados.add(new ChamadoGeradoResumo(
                    chamado.getId(),
                    chamado.getProtocolo(),
                    idEq,
                    identificacao));
        }

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "GERAR_CHAMADOS_CHECKLIST");
        detalhes.put("chamadosCriados", criados.stream().map(ChamadoGeradoResumo::protocolo).toList());
        detalhes.put("equipamentosIgnoradosJaAbertos", ignoradosJaAbertos);

        return new GeracaoChamadosChecklistResult(
                checklist.getId(),
                criados,
                ignoradosJaAbertos,
                detalhes);
    }

    private List<ChecklistItem> resolverItensAlvo(
            Command command,
            Map<Long, ChecklistItem> defeituososPorEquipamento) {
        if (command == null || command.equipamentoIds() == null || command.equipamentoIds().isEmpty()) {
            return List.copyOf(defeituososPorEquipamento.values());
        }
        Set<Long> unicos = new LinkedHashSet<>(command.equipamentoIds());
        List<ChecklistItem> selecionados = new ArrayList<>();
        for (Long eqId : unicos) {
            ChecklistItem item = defeituososPorEquipamento.get(eqId);
            if (item == null) {
                throw new BusinessRuleException(
                        "EQUIPAMENTO_NAO_MARCADO_COM_DEFEITO",
                        "O equipamento " + eqId + " não foi marcado como COM_DEFEITO neste checklist.");
            }
            selecionados.add(item);
        }
        return selecionados;
    }

    private String resolverIdentificacao(EquipamentoAtivo eq, Long idEq) {
        if (eq == null) {
            return "Equipamento #" + idEq;
        }
        String codigo = eq.getNumeroPatrimonio() != null ? eq.getNumeroPatrimonio() : eq.getTagInterna();
        return eq.getCategoria() + " (" + codigo + ")";
    }

    private String construirDescricao(Long checklistId, String identificacao, String observacaoTecnica) {
        StringBuilder sb = new StringBuilder("Falha identificada em checklist #")
                .append(checklistId)
                .append(" — ")
                .append(identificacao);
        if (observacaoTecnica != null && !observacaoTecnica.isBlank()) {
            sb.append(": ").append(observacaoTecnica.trim());
        } else {
            sb.append(": Equipamento marcado como COM_DEFEITO durante aferição.");
        }
        return sb.toString();
    }

    public record Command(
            CategoriaProblema categoriaProblema,
            List<Long> equipamentoIds) {
    }
}
