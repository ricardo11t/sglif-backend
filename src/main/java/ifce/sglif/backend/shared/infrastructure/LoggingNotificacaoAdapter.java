package ifce.sglif.backend.shared.infrastructure;

import ifce.sglif.backend.shared.application.ChamadoAbertoComDocenteEvent;
import ifce.sglif.backend.shared.application.DocenteVinculadoEvent;
import ifce.sglif.backend.shared.application.NotificacaoPort;
import ifce.sglif.backend.shared.application.OrdemServicoAguardandoPecaEvent;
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
}
