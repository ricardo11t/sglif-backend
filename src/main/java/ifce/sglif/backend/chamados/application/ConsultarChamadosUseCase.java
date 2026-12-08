package ifce.sglif.backend.chamados.application;

import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.ChamadoDetalheView;
import ifce.sglif.backend.chamados.domain.ChamadoQueryPort;
import ifce.sglif.backend.chamados.domain.ChamadoResumoView;
import ifce.sglif.backend.chamados.domain.EquipamentoOpcaoChamadoView;
import ifce.sglif.backend.chamados.domain.PrioridadeChamado;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.chamados.domain.TipoChamado;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort;
import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort.LaboratorioInfo;
import ifce.sglif.backend.shared.application.AuthenticatedActor;
import ifce.sglif.backend.shared.application.CurrentActorProvider;
import ifce.sglif.backend.shared.domain.BusinessRuleException;
import ifce.sglif.backend.shared.domain.ForbiddenDomainException;
import ifce.sglif.backend.shared.domain.PageResult;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ConsultarChamadosUseCase {

    private final ChamadoQueryPort chamadoQueryPort;
    private final LaboratorioAccessLookupPort laboratorioLookup;
    private final CurrentActorProvider currentActorProvider;

    public ConsultarChamadosUseCase(
            ChamadoQueryPort chamadoQueryPort,
            LaboratorioAccessLookupPort laboratorioLookup,
            CurrentActorProvider currentActorProvider) {
        this.chamadoQueryPort = chamadoQueryPort;
        this.laboratorioLookup = laboratorioLookup;
        this.currentActorProvider = currentActorProvider;
    }

    @Transactional(readOnly = true)
    public PageResult<ChamadoResumoView> listar(
            StatusChamado statusChamado,
            TipoChamado tipoChamado,
            PrioridadeChamado prioridade,
            CategoriaProblema categoriaProblema,
            Long laboratorioId,
            String busca,
            int page,
            int size) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        Long somenteSolicitanteId = null;
        Long participanteDocenteOuSolicitanteId = null;

        if ("ALUNO".equalsIgnoreCase(actor.perfilAcesso())) {
            somenteSolicitanteId = actor.idUsuario();
        } else if ("DOCENTE".equalsIgnoreCase(actor.perfilAcesso())) {
            participanteDocenteOuSolicitanteId = actor.idUsuario();
        }

        int safePage = Math.max(0, page);
        int safeSize = Math.clamp(size, 1, 100);
        return chamadoQueryPort.listarPaginado(
                statusChamado,
                tipoChamado,
                prioridade,
                categoriaProblema,
                laboratorioId,
                busca,
                somenteSolicitanteId,
                participanteDocenteOuSolicitanteId,
                safePage,
                safeSize);
    }

    @Transactional(readOnly = true)
    public ChamadoDetalheView buscarPorId(Long idChamado) {
        AuthenticatedActor actor = currentActorProvider.requireCurrentActor();
        boolean ehEquipeTecnica = "ADMINISTRADOR".equalsIgnoreCase(actor.perfilAcesso())
                || "TECNICO".equalsIgnoreCase(actor.perfilAcesso());

        ChamadoDetalheView detalhe = chamadoQueryPort.buscarDetalhePorId(idChamado, ehEquipeTecnica)
                .orElseThrow(() -> new ResourceNotFoundException("CHAMADO_NOT_FOUND", "Chamado não encontrado."));

        if ("ALUNO".equalsIgnoreCase(actor.perfilAcesso())
                && !actor.idUsuario().equals(detalhe.idSolicitante())) {
            throw new ForbiddenDomainException(
                    "CHAMADO_ACESSO_NEGADO",
                    "Você não possui permissão para visualizar chamados de outros usuários.");
        }
        if ("DOCENTE".equalsIgnoreCase(actor.perfilAcesso())
                && !actor.idUsuario().equals(detalhe.idSolicitante())
                && !actor.idUsuario().equals(detalhe.idDocentePresente())) {
            throw new ForbiddenDomainException(
                    "CHAMADO_ACESSO_NEGADO",
                    "Você só pode visualizar chamados em que seja solicitante ou docente presente.");
        }

        return detalhe;
    }

    @Transactional(readOnly = true)
    public List<EquipamentoOpcaoChamadoView> listarEquipamentosOpcoes(Long idLaboratorio) {
        LaboratorioInfo lab = laboratorioLookup.buscarPorId(idLaboratorio)
                .orElseThrow(() -> new ResourceNotFoundException("LABORATORIO_NOT_FOUND", "Laboratório não encontrado."));
        if (!lab.isAtivo()) {
            throw new BusinessRuleException(
                    "LABORATORIO_INATIVO",
                    "Laboratório selecionado encontra-se inativo.");
        }
        return chamadoQueryPort.listarEquipamentosOpcoesPorLaboratorio(lab.id());
    }
}
