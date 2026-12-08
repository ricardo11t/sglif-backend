package ifce.sglif.backend.chamados.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.ChamadoDetalheView;
import ifce.sglif.backend.chamados.domain.ChamadoQueryPort;
import ifce.sglif.backend.chamados.domain.ChamadoRepository;
import ifce.sglif.backend.chamados.domain.PrioridadeChamado;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import ifce.sglif.backend.usuarios.domain.TecnicoAtivoLookupPort;
import ifce.sglif.backend.usuarios.domain.TecnicoAtivoLookupPort.TecnicoCadastroStatus;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TriarChamadoUseCase {

    private final ChamadoRepository chamadoRepository;
    private final ChamadoQueryPort chamadoQueryPort;
    private final TecnicoAtivoLookupPort tecnicoLookup;
    private final Clock clock;

    public TriarChamadoUseCase(
            ChamadoRepository chamadoRepository,
            ChamadoQueryPort chamadoQueryPort,
            TecnicoAtivoLookupPort tecnicoLookup,
            Clock clock) {
        this.chamadoRepository = chamadoRepository;
        this.chamadoQueryPort = chamadoQueryPort;
        this.tecnicoLookup = tecnicoLookup;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "CHAMADO")
    public ChamadoAuditableResult executar(Long idChamado, Command command) {
        Chamado chamado = chamadoRepository.buscarPorId(idChamado)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CHAMADO_NOT_FOUND",
                        "Chamado não encontrado."));

        if (command.idTecnicoAtribuido() == null) {
            throw new BusinessRuleException(
                    "TECNICO_OBRIGATORIO",
                    "É obrigatório atribuir um técnico responsável na triagem.");
        }

        TecnicoCadastroStatus tecnico = tecnicoLookup.buscarPorId(command.idTecnicoAtribuido())
                .orElseThrow(() -> new BusinessRuleException(
                        "TECNICO_INVALIDO",
                        "Técnico responsável informado não encontrado."));
        if (!tecnico.podeAtuarComoTecnico()) {
            throw new BusinessRuleException(
                    "TECNICO_INVALIDO",
                    "O usuário selecionado não está ativo ou não possui perfil técnico.");
        }

        chamado.triar(
                command.categoriaProblema(),
                command.prioridade(),
                tecnico.id(),
                clock.instant());
        Chamado salvo = chamadoRepository.salvar(chamado);

        ChamadoDetalheView detalhe = chamadoQueryPort.buscarDetalhePorId(salvo.getId(), true).orElseThrow();

        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "TRIAR_CHAMADO");
        detalhes.put("protocolo", salvo.getProtocolo());
        detalhes.put("categoriaProblema", salvo.getCategoriaProblema().name());
        detalhes.put("prioridade", salvo.getPrioridade().name());
        detalhes.put("idTecnicoAtribuido", salvo.getIdTecnicoAtribuido());
        detalhes.put("statusChamado", salvo.getStatusChamado().name());

        return new ChamadoAuditableResult(detalhe, AcaoAuditoria.UPDATE, detalhes);
    }

    public record Command(
            CategoriaProblema categoriaProblema,
            PrioridadeChamado prioridade,
            Long idTecnicoAtribuido) {
    }
}
