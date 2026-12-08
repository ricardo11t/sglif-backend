package ifce.sglif.backend.auditoria.application;

import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.auditoria.domain.LogAuditoria;
import ifce.sglif.backend.auditoria.domain.LogAuditoriaRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class RegistrarAuditoriaUseCase {

    private final LogAuditoriaRepository repository;
    private final Clock clock;

    public RegistrarAuditoriaUseCase(LogAuditoriaRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional
    public void registrar(
            Long idUsuario,
            AcaoAuditoria acao,
            String entidade,
            Long idRegistroAfetado,
            Map<String, Object> detalhes,
            String ipOrigem) {
        LogAuditoria entry = LogAuditoria.registrar(
                idUsuario,
                acao,
                entidade,
                idRegistroAfetado,
                detalhes,
                Instant.now(clock),
                ipOrigem);
        repository.salvar(entry);
    }
}
