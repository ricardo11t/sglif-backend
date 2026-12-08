package ifce.sglif.backend.checklists.application;

import ifce.sglif.backend.checklists.domain.ItemAfericaoLaboratorioView;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort.LaboratorioInfo;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ListarItensAfericaoLaboratorioUseCase {

    private final LaboratorioAccessLookupPort laboratorioLookup;
    private final EquipamentoAtivoRepository equipamentoRepository;

    public ListarItensAfericaoLaboratorioUseCase(
            LaboratorioAccessLookupPort laboratorioLookup,
            EquipamentoAtivoRepository equipamentoRepository) {
        this.laboratorioLookup = laboratorioLookup;
        this.equipamentoRepository = equipamentoRepository;
    }

    @Transactional(readOnly = true)
    public List<ItemAfericaoLaboratorioView> executar(Long labId) {
        LaboratorioInfo lab = laboratorioLookup.buscarPorId(labId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "LABORATORIO_NOT_FOUND",
                        "Laboratório não encontrado."));
        if (!lab.isAtivo()) {
            throw new BusinessRuleException(
                    "LABORATORIO_INATIVO",
                    "Não é possível realizar checklist em um laboratório inativo.");
        }

        return equipamentoRepository.listarAtivosNaoBaixadosPorLaboratorio(labId).stream()
                .map(eq -> toView(eq))
                .toList();
    }

    private ItemAfericaoLaboratorioView toView(EquipamentoAtivo eq) {
        boolean avaliavel = eq.podeSerAvaliadoEmChecklist();
        String motivoBloqueio = null;
        if (!avaliavel) {
            motivoBloqueio = eq.getStatusOperacional() == StatusOperacionalEquipamento.EM_MANUTENCAO
                    ? "Equipamento em manutenção técnica (somente leitura durante vistoria)"
                    : "Equipamento em transferência entre laboratórios (somente leitura durante vistoria)";
        }
        return new ItemAfericaoLaboratorioView(
                eq.getId(),
                eq.getNumeroPatrimonio(),
                eq.getTagInterna(),
                eq.getCategoria(),
                eq.getFabricanteModelo(),
                eq.getStatusOperacional(),
                avaliavel,
                motivoBloqueio);
    }
}
