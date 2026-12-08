package ifce.sglif.backend.shared.infrastructure;

import ifce.sglif.backend.shared.application.ChamadoAbertoComDocenteEvent;
import ifce.sglif.backend.shared.application.DocenteVinculadoEvent;
import ifce.sglif.backend.shared.application.NotificacaoPort;
import ifce.sglif.backend.shared.application.OrdemServicoAguardandoPecaEvent;
import ifce.sglif.backend.shared.application.SolicitacaoAcessoCriadaEvent;
import ifce.sglif.backend.shared.application.SolicitacaoAcessoDecididaEvent;
import ifce.sglif.backend.shared.application.UsuarioCadastradoEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * MVP notification adapter recording domain notification events after transaction commit.
 */
@Component
public class LoggingNotificacaoAdapter implements NotificacaoPort {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificacaoAdapter.class);

    @Override
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void notificarUsuarioCadastrado(UsuarioCadastradoEvent event) {
        log.info("Notificação MVP [BOAS_VINDAS] usuarioId={} email={} perfil={} viaImportacao={}",
                event.idUsuario(), event.emailInstitucional(), event.perfilAcesso(), event.viaImportacao());
    }

    @Override
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void notificarDocenteVinculado(DocenteVinculadoEvent event) {
        log.info("Notificação MVP [VINCULO_DOCENTE] vinculoId={} docenteId={} laboratorioId={} tipo={}",
                event.idVinculo(), event.idDocente(), event.idLaboratorio(), event.tipoVinculo());
    }

    @Override
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void notificarDocenteChamadoAberto(ChamadoAbertoComDocenteEvent event) {
        log.info("Notificação MVP [CHAMADO_DOCENTE_PRESENTE] chamadoId={} protocolo={} docenteId={} solicitanteId={} labId={}",
                event.idChamado(), event.protocolo(), event.idDocentePresente(), event.idSolicitante(), event.idLaboratorio());
    }

    @Override
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void notificarAdminFaltaPeca(OrdemServicoAguardandoPecaEvent event) {
        log.info("Notificação MVP [OS_AGUARDANDO_PECA] osId={} chamadoId={} protocolo={} tecnicoId={} motivo={}",
                event.idOs(), event.idChamado(), event.protocolo(), event.idTecnico(), event.motivo());
    }

    @Override
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void notificarSolicitacaoAcesso(SolicitacaoAcessoCriadaEvent event) {
        log.info("Notificação MVP [SOLICITACAO_ACESSO_CRIADA] chamadoId={} protocolo={} docenteId={} labId={} inicio={} fim={}",
                event.idChamado(), event.protocolo(), event.idDocenteSolicitante(),
                event.idLaboratorio(), event.dataInicio(), event.dataFim());
    }

    @Override
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT, fallbackExecution = true)
    public void notificarDecisaoSolicitacaoAcesso(SolicitacaoAcessoDecididaEvent event) {
        log.info("Notificação MVP [SOLICITACAO_ACESSO_DECIDIDA] chamadoId={} protocolo={} docenteId={} labId={} aprovada={} motivo={}",
                event.idChamado(), event.protocolo(), event.idDocenteSolicitante(),
                event.idLaboratorio(), event.aprovada(), event.motivo());
    }
}
