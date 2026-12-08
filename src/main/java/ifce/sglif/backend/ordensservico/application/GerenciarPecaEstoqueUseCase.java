package ifce.sglif.backend.ordensservico.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.ordensservico.domain.PecaEstoque;
import ifce.sglif.backend.ordensservico.domain.PecaEstoqueQueryPort;
import ifce.sglif.backend.ordensservico.domain.PecaEstoqueRepository;
import ifce.sglif.backend.ordensservico.domain.PecaEstoqueView;
import ifce.sglif.backend.shared.domain.PageResult;
import ifce.sglif.backend.shared.domain.ResourceConflictException;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GerenciarPecaEstoqueUseCase {

    private final PecaEstoqueRepository pecaEstoqueRepository;
    private final PecaEstoqueQueryPort pecaEstoqueQueryPort;
    private final Clock clock;

    public GerenciarPecaEstoqueUseCase(
            PecaEstoqueRepository pecaEstoqueRepository,
            PecaEstoqueQueryPort pecaEstoqueQueryPort,
            Clock clock) {
        this.pecaEstoqueRepository = pecaEstoqueRepository;
        this.pecaEstoqueQueryPort = pecaEstoqueQueryPort;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public PageResult<PecaEstoqueView> listar(
            String busca,
            String categoria,
            boolean incluirInativas,
            int page,
            int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.clamp(size, 1, 100);
        return pecaEstoqueQueryPort.listarPaginado(busca, categoria, incluirInativas, safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public PecaEstoqueView buscarPorId(Long idPeca) {
        return pecaEstoqueQueryPort.buscarPorId(idPeca)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "PECA_NOT_FOUND",
                        "Peça de estoque não encontrada."));
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.INSERT, entidade = "PECA_ESTOQUE")
    public PecaEstoqueAuditableResult criar(CriarPecaCommand command) {
        String normalizedSku = command.codigoSku() != null
                ? command.codigoSku().trim().toUpperCase(Locale.ROOT)
                : "";
        if (!normalizedSku.isEmpty() && pecaEstoqueRepository.existePorCodigoSku(normalizedSku)) {
            throw new ResourceConflictException(
                    "SKU_DUPLICADO",
                    "Já existe uma peça cadastrada com o código SKU '" + normalizedSku + "'.");
        }

        Instant agora = clock.instant();
        PecaEstoque nova = PecaEstoque.criar(
                command.codigoSku(),
                command.nomeDescricao(),
                command.categoria(),
                command.quantidadeDisponivel(),
                command.estoqueMinimo(),
                agora);
        PecaEstoque salva = pecaEstoqueRepository.salvar(nova);

        PecaEstoqueView view = pecaEstoqueQueryPort.buscarPorId(salva.getId()).orElseThrow();
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("codigoSku", view.codigoSku());
        detalhes.put("nomeDescricao", view.nomeDescricao());
        detalhes.put("quantidadeDisponivel", view.quantidadeDisponivel());
        return new PecaEstoqueAuditableResult(view, AcaoAuditoria.INSERT, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "PECA_ESTOQUE")
    public PecaEstoqueAuditableResult atualizar(Long idPeca, AtualizarPecaCommand command) {
        PecaEstoque peca = requirePeca(idPeca);
        peca.atualizar(command.nomeDescricao(), command.categoria(), command.estoqueMinimo(), clock.instant());
        PecaEstoque salva = pecaEstoqueRepository.salvar(peca);

        PecaEstoqueView view = pecaEstoqueQueryPort.buscarPorId(salva.getId()).orElseThrow();
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "ATUALIZAR_PECA");
        detalhes.put("codigoSku", view.codigoSku());
        detalhes.put("estoqueMinimo", view.estoqueMinimo());
        return new PecaEstoqueAuditableResult(view, AcaoAuditoria.UPDATE, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "PECA_ESTOQUE")
    public PecaEstoqueAuditableResult registrarEntrada(Long idPeca, int quantidade) {
        PecaEstoque peca = requirePeca(idPeca);
        peca.adicionarEstoque(quantidade, clock.instant());
        PecaEstoque salva = pecaEstoqueRepository.salvar(peca);

        PecaEstoqueView view = pecaEstoqueQueryPort.buscarPorId(salva.getId()).orElseThrow();
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "ENTRADA_ESTOQUE");
        detalhes.put("codigoSku", view.codigoSku());
        detalhes.put("quantidadeAdicionada", quantidade);
        detalhes.put("quantidadeDisponivel", view.quantidadeDisponivel());
        return new PecaEstoqueAuditableResult(view, AcaoAuditoria.UPDATE, detalhes);
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.SOFT_DELETE, entidade = "PECA_ESTOQUE")
    public PecaEstoqueAuditableResult inativar(Long idPeca) {
        PecaEstoque peca = requirePeca(idPeca);
        peca.inativar(clock.instant());
        PecaEstoque salva = pecaEstoqueRepository.salvar(peca);

        PecaEstoqueView view = pecaEstoqueQueryPort.buscarPorId(salva.getId()).orElseThrow();
        Map<String, Object> detalhes = new LinkedHashMap<>();
        detalhes.put("operacao", "INATIVAR_PECA");
        detalhes.put("codigoSku", view.codigoSku());
        return new PecaEstoqueAuditableResult(view, AcaoAuditoria.SOFT_DELETE, detalhes);
    }

    private PecaEstoque requirePeca(Long idPeca) {
        return pecaEstoqueRepository.buscarPorId(idPeca)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "PECA_NOT_FOUND",
                        "Peça de estoque não encontrada."));
    }

    public record CriarPecaCommand(
            String codigoSku,
            String nomeDescricao,
            String categoria,
            int quantidadeDisponivel,
            int estoqueMinimo) {
    }

    public record AtualizarPecaCommand(
            String nomeDescricao,
            String categoria,
            int estoqueMinimo) {
    }
}
