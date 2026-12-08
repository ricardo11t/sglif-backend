package ifce.sglif.backend.chamados.application;

import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.ChamadoRepository;
import ifce.sglif.backend.chamados.domain.ProtocoloGeneratorPort;
import ifce.sglif.backend.chamados.domain.TipoChamado;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Application service exposing Phase 2 ticket operations for asset movement tracking and checklist maintenance opening.
 */
@Service
public class ChamadoOperacionalService {

    private final ChamadoRepository chamadoRepository;
    private final ProtocoloGeneratorPort protocoloGenerator;
    private final Clock clock;

    public ChamadoOperacionalService(
            ChamadoRepository chamadoRepository,
            ProtocoloGeneratorPort protocoloGenerator,
            Clock clock) {
        this.chamadoRepository = chamadoRepository;
        this.protocoloGenerator = protocoloGenerator;
        this.clock = clock;
    }

    @Transactional
    public Chamado abrirMovimentacao(
            Long idSolicitante,
            Long idLabOrigem,
            Long idLabDestino,
            Long idEquipamento,
            String justificativa) {
        LocalDate hoje = LocalDate.now(clock);
        Instant agora = clock.instant();
        String protocolo = protocoloGenerator.proximoProtocolo(hoje);
        Chamado chamado = Chamado.abrirMovimentacao(
                protocolo,
                idSolicitante,
                idLabOrigem,
                idLabDestino,
                idEquipamento,
                justificativa,
                agora);
        return chamadoRepository.salvar(chamado);
    }

    @Transactional
    public Chamado concluirMovimentacao(Long chamadoId) {
        Chamado chamado = chamadoRepository.buscarPorId(chamadoId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CHAMADO_NOT_FOUND",
                        "Chamado de movimentação não encontrado."));
        if (chamado.getTipoChamado() != TipoChamado.MOVIMENTACAO) {
            throw new BusinessRuleException(
                    "CHAMADO_NAO_MOVIMENTACAO",
                    "O chamado informado não é uma movimentação de equipamento.");
        }
        chamado.confirmarRecebimento(clock.instant());
        return chamadoRepository.salvar(chamado);
    }

    @Transactional
    public Chamado cancelarMovimentacao(Long chamadoId, String motivo) {
        Chamado chamado = chamadoRepository.buscarPorId(chamadoId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CHAMADO_NOT_FOUND",
                        "Chamado de movimentação não encontrado."));
        if (chamado.getTipoChamado() != TipoChamado.MOVIMENTACAO) {
            throw new BusinessRuleException(
                    "CHAMADO_NAO_MOVIMENTACAO",
                    "O chamado informado não é uma movimentação de equipamento.");
        }
        chamado.cancelar(motivo, clock.instant());
        return chamadoRepository.salvar(chamado);
    }

    @Transactional(readOnly = true)
    public boolean existeManutencaoAbertaParaEquipamento(Long idEquipamento) {
        return chamadoRepository.existeChamadoManutencaoAbertoParaEquipamento(idEquipamento);
    }

    @Transactional
    public Chamado abrirManutencaoChecklist(
            Long idSolicitante,
            Long idLabOrigem,
            Long idEquipamento,
            CategoriaProblema categoria,
            String descricao) {
        LocalDate hoje = LocalDate.now(clock);
        Instant agora = clock.instant();
        String protocolo = protocoloGenerator.proximoProtocolo(hoje);
        Chamado chamado = Chamado.abrirManutencaoAutomatica(
                protocolo,
                idSolicitante,
                idLabOrigem,
                idEquipamento,
                categoria,
                descricao,
                agora);
        return chamadoRepository.salvar(chamado);
    }

    @Transactional
    public Chamado concluirChamadoPorOrdemServico(Long chamadoId) {
        Chamado chamado = chamadoRepository.buscarPorId(chamadoId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "CHAMADO_NOT_FOUND",
                        "Chamado vinculado à Ordem de Serviço não encontrado."));
        chamado.concluirPorOrdemServico(clock.instant());
        return chamadoRepository.salvar(chamado);
    }
}
