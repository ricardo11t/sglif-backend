package ifce.sglif.backend.inventario.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.EquipamentoView;
import ifce.sglif.backend.inventario.domain.TagInternaGeneratorPort;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort.LaboratorioInfo;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceConflictException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CadastrarEquipamentoUseCase {

    private final EquipamentoAtivoRepository equipamentoRepository;
    private final TagInternaGeneratorPort tagInternaGenerator;
    private final LaboratorioAccessLookupPort laboratorioLookup;
    private final Clock clock;

    public CadastrarEquipamentoUseCase(
            EquipamentoAtivoRepository equipamentoRepository,
            TagInternaGeneratorPort tagInternaGenerator,
            LaboratorioAccessLookupPort laboratorioLookup,
            Clock clock) {
        this.equipamentoRepository = equipamentoRepository;
        this.tagInternaGenerator = tagInternaGenerator;
        this.laboratorioLookup = laboratorioLookup;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.INSERT, entidade = "EQUIPAMENTO_ATIVO")
    public EquipamentoAuditableResult executar(Command command) {
        LaboratorioInfo lab = laboratorioLookup.buscarPorId(command.idLaboratorio())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "LABORATORIO_NOT_FOUND",
                        "Laboratório não encontrado."));
        if (!lab.isAtivo()) {
            throw new BusinessRuleException(
                    "LABORATORIO_INATIVO",
                    "Não é possível cadastrar equipamento em um laboratório inativo.");
        }

        String patrimonio = EquipamentoAtivo.normalizeNullable(command.numeroPatrimonio());
        if (patrimonio != null && equipamentoRepository.existePorNumeroPatrimonio(patrimonio)) {
            throw new ResourceConflictException(
                    "PATRIMONIO_DUPLICADO",
                    "Já existe um equipamento cadastrado com este número de patrimônio.");
        }

        String tagInterna = patrimonio == null ? tagInternaGenerator.gerarProximaTag() : null;
        EquipamentoAtivo novo = EquipamentoAtivo.criar(
                lab.id(),
                patrimonio,
                tagInterna,
                command.categoria(),
                command.fabricanteModelo(),
                clock.instant());

        EquipamentoAtivo salvo;
        try {
            salvo = equipamentoRepository.salvar(novo);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceConflictException(
                    "EQUIPAMENTO_DUPLICADO",
                    "Já existe um equipamento cadastrado com o patrimônio ou tag interna informada.");
        }

        EquipamentoView view = equipamentoRepository.buscarDetalhePorId(salvo.getId())
                .orElseThrow();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("idLaboratorio", lab.id());
        detalhes.put("categoria", salvo.getCategoria());
        if (salvo.getNumeroPatrimonio() != null) {
            detalhes.put("numeroPatrimonio", salvo.getNumeroPatrimonio());
        }
        if (salvo.getTagInterna() != null) {
            detalhes.put("tagInterna", salvo.getTagInterna());
        }

        return new EquipamentoAuditableResult(view, AcaoAuditoria.INSERT, detalhes);
    }

    public record Command(
            Long idLaboratorio,
            String numeroPatrimonio,
            String categoria,
            String fabricanteModelo) {
    }
}
