package ifce.sglif.backend.inventario.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.EquipamentoView;
import ifce.sglif.backend.inventario.domain.TagInternaGeneratorPort;
import ifce.sglif.backend.shared.domain.ResourceConflictException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AtualizarEquipamentoUseCase {

    private final EquipamentoAtivoRepository equipamentoRepository;
    private final TagInternaGeneratorPort tagInternaGenerator;
    private final Clock clock;

    public AtualizarEquipamentoUseCase(
            EquipamentoAtivoRepository equipamentoRepository,
            TagInternaGeneratorPort tagInternaGenerator,
            Clock clock) {
        this.equipamentoRepository = equipamentoRepository;
        this.tagInternaGenerator = tagInternaGenerator;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "EQUIPAMENTO_ATIVO")
    public EquipamentoAuditableResult executar(Long id, Command command) {
        EquipamentoAtivo equipamento = equipamentoRepository.buscarPorId(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "EQUIPAMENTO_NOT_FOUND",
                        "Equipamento não encontrado."));

        String patrimonio = EquipamentoAtivo.normalizeNullable(command.numeroPatrimonio());
        if (patrimonio != null && equipamentoRepository.existePorNumeroPatrimonioOutroId(patrimonio, id)) {
            throw new ResourceConflictException(
                    "PATRIMONIO_DUPLICADO",
                    "Já existe outro equipamento cadastrado com este número de patrimônio.");
        }

        String tagFallback = (patrimonio == null && equipamento.getTagInterna() == null)
                ? tagInternaGenerator.gerarProximaTag()
                : null;

        equipamento.atualizarDadosCadastrais(
                patrimonio,
                tagFallback,
                command.categoria(),
                command.fabricanteModelo(),
                clock.instant());

        EquipamentoAtivo salvo;
        try {
            salvo = equipamentoRepository.salvar(equipamento);
        } catch (DataIntegrityViolationException ex) {
            throw new ResourceConflictException(
                    "PATRIMONIO_DUPLICADO",
                    "Já existe outro equipamento cadastrado com este número de patrimônio.");
        }

        EquipamentoView view = equipamentoRepository.buscarDetalhePorId(salvo.getId())
                .orElseThrow();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("categoria", salvo.getCategoria());
        if (salvo.getNumeroPatrimonio() != null) {
            detalhes.put("numeroPatrimonio", salvo.getNumeroPatrimonio());
        }
        if (salvo.getTagInterna() != null) {
            detalhes.put("tagInterna", salvo.getTagInterna());
        }

        return new EquipamentoAuditableResult(view, AcaoAuditoria.UPDATE, detalhes);
    }

    public record Command(
            String numeroPatrimonio,
            String categoria,
            String fabricanteModelo) {
    }
}
