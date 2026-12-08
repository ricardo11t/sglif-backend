package ifce.sglif.backend.ordensservico.application;

import ifce.sglif.backend.ordensservico.domain.OrdemServicoDetalheView;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoQueryPort;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoResumoView;
import ifce.sglif.backend.ordensservico.domain.StatusReparo;
import ifce.sglif.backend.shared.domain.PageResult;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarOrdensServicoUseCase {

    private final OrdemServicoQueryPort ordemServicoQueryPort;
    private final Clock clock;

    public ConsultarOrdensServicoUseCase(OrdemServicoQueryPort ordemServicoQueryPort, Clock clock) {
        this.ordemServicoQueryPort = ordemServicoQueryPort;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResult<OrdemServicoResumoView> listar(
            StatusReparo statusReparo,
            Long tecnicoId,
            Long laboratorioId,
            String busca,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.clamp(size, 1, 100);
        return ordemServicoQueryPort.listarPaginado(
                statusReparo,
                tecnicoId,
                laboratorioId,
                busca,
                clock.instant(),
                safePage,
                safeSize);
    }

    @Transactional(readOnly = true)
    public OrdemServicoDetalheView buscarPorId(Long idOs) {
        return ordemServicoQueryPort.buscarDetalhePorId(idOs, clock.instant())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "ORDEM_SERVICO_NOT_FOUND",
                        "Ordem de Serviço não encontrada."));
    }
}
