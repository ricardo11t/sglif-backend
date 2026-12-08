package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.LaboratorioResumo;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AlterarStatusLaboratorioUseCase {

    private final LaboratorioRepository laboratorioRepository;
    private final Clock clock;

    public AlterarStatusLaboratorioUseCase(LaboratorioRepository laboratorioRepository, Clock clock) {
        this.laboratorioRepository = laboratorioRepository;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "LABORATORIO")
    public LaboratorioAuditableResult executar(
            Long idLaboratorio,
            StatusLaboratorio novoStatus,
            LocalDate previsaoRetorno) {
        Laboratorio lab = laboratorioRepository.buscarPorId(idLaboratorio)
                .orElseThrow(() -> new ResourceNotFoundException("LAB_NOT_FOUND", "Laboratório não encontrado."));

        Instant agora = Instant.now(clock);
        AcaoAuditoria acao;
        if (novoStatus == StatusLaboratorio.ATIVO) {
            laboratorioRepository.buscarAtivoPorBlocoESalaOutroId(lab.getBloco(), lab.getSala(), idLaboratorio)
                    .ifPresent(existing -> {
                        throw LaboratorioConflictHelper.conflictException(existing);
                    });
            lab.ativar(agora);
            acao = AcaoAuditoria.UPDATE;
        } else {
            lab.inativar(previsaoRetorno, agora);
            acao = AcaoAuditoria.SOFT_DELETE;
        }

        Laboratorio salvo = laboratorioRepository.salvar(lab);
        return new LaboratorioAuditableResult(
                LaboratorioResumo.from(salvo, false),
                acao,
                Map.of("statusLaboratorio", salvo.getStatusLaboratorio().name()));
    }
}
