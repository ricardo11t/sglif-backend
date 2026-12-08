package ifce.sglif.backend.chamados.application;

import ifce.sglif.backend.chamados.domain.SolicitacaoAcessoQueryPort;
import ifce.sglif.backend.chamados.domain.SolicitacaoAcessoView;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.ForbiddenDomainException;
import ifce.sglif.backend.shared.domain.PageResult;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarSolicitacoesAcessoUseCase {

    private final SolicitacaoAcessoQueryPort queryPort;
    private final CurrentActorProvider currentActorProvider;

    public ConsultarSolicitacoesAcessoUseCase(
            SolicitacaoAcessoQueryPort queryPort,
            CurrentActorProvider currentActorProvider) {
        this.queryPort = queryPort;
        this.currentActorProvider = currentActorProvider;
    }

    @Transactional(readOnly = true)
    public PageResult<SolicitacaoAcessoView> listar(
            StatusChamado status,
            Long laboratorioId,
            String busca,
            int page,
            int size) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        Long somenteSolicitanteId = "ADMINISTRADOR".equalsIgnoreCase(actor.perfilAcesso())
                ? null
                : actor.idUsuario();
        int safePage = Math.max(0, page);
        int safeSize = Math.clamp(size, 1, 100);
        return queryPort.listarPaginado(status, laboratorioId, somenteSolicitanteId, busca, safePage, safeSize);
    }

    @Transactional(readOnly = true)
    public SolicitacaoAcessoView buscarPorId(Long idChamado) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        SolicitacaoAcessoView view = queryPort.buscarPorId(idChamado)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "SOLICITACAO_NOT_FOUND",
                        "Solicitação de acesso não encontrada."));

        boolean ehAdmin = "ADMINISTRADOR".equalsIgnoreCase(actor.perfilAcesso());
        if (!ehAdmin && !actor.idUsuario().equals(view.idSolicitante())) {
            throw new ForbiddenDomainException(
                    "SOLICITACAO_ACESSO_NEGADA",
                    "Você não possui permissão para visualizar solicitações de outros docentes.");
        }
        return view;
    }
}
