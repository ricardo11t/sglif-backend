package ifce.sglif.backend.shared.infrastructure;

import ifce.sglif.backend.shared.application.EmailSenderPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class LoggingEmailSenderAdapter implements EmailSenderPort {

    private static final Logger log = LoggerFactory.getLogger(LoggingEmailSenderAdapter.class);

    @Override
    public void enviarCodigoPrimeiroAcesso(
            String destinatarioEmail,
            String nomeUsuario,
            String codigoSeisDigitos,
            int validadeMinutos) {
        log.info(
                "[SGLIF-EMAIL] Primeiro Acesso para {} ({}): código={} (válido por {} min)",
                nomeUsuario,
                destinatarioEmail,
                codigoSeisDigitos,
                validadeMinutos);
    }
}
