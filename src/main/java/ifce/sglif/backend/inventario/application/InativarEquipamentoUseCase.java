package ifce.sglif.backend.inventario.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.EquipamentoView;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InativarEquipamentoUseCase {

    private final EquipamentoAtivoRepository equipamentoRepository;
    private final Clock clock;

    public InativarEquipamentoUseCase(EquipamentoAtivoRepository equipamentoRepository, Clock clock) {
        this.equipamentoRepository = equipamentoRepository;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.SOFT_DELETE, entidade = "EQUIPAMENTO_ATIVO")
    public EquipamentoAuditableResult executar(Long id) {
        EquipamentoAtivo equipamento = equipamentoRepository.buscarPorId(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "EQUIPAMENTO_NOT_FOUND",
                        "Equipamento não encontrado."));

        boolean possuiOsAberta = equipamentoRepository.possuiOrdemServicoAberta(id);
        equipamento.inativar(possuiOsAberta, clock.instant());
        EquipamentoAtivo salvo = equipamentoRepository.salvar(equipamento);

        EquipamentoView view = equipamentoRepository.buscarDetalhePorId(salvo.getId())
                .orElseThrow();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("statusOperacional", salvo.getStatusOperacional().name());
        detalhes.put("idLaboratorio", salvo.getIdLaboratorio());

        return new EquipamentoAuditableResult(view, AcaoAuditoria.SOFT_DELETE, detalhes);
    }
}
