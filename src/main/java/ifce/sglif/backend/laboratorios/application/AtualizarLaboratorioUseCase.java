package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.auditoria.application.Auditavel;
import ifce.sglif.backend.auditoria.domain.AcaoAuditoria;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.LaboratorioResumo;
import ifce.sglif.backend.shared.domain.ResourceNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AtualizarLaboratorioUseCase {

    private final LaboratorioRepository laboratorioRepository;
    private final Clock clock;

    public AtualizarLaboratorioUseCase(LaboratorioRepository laboratorioRepository, Clock clock) {
        this.laboratorioRepository = laboratorioRepository;
        this.clock = clock;
    }

    @Transactional
    @Auditavel(acao = AcaoAuditoria.UPDATE, entidade = "LABORATORIO")
    public LaboratorioAuditableResult executar(Long idLaboratorio, Command command) {
        Laboratorio lab = laboratorioRepository.buscarPorId(idLaboratorio)
                .orElseThrow(() -> new ResourceNotFoundException("LAB_NOT_FOUND", "Laboratório não encontrado."));

        lab.atualizar(
                command.nomeIdentificacao(),
                command.bloco(),
                command.sala(),
                command.curso(),
                command.capacidadeAlunos(),
                Instant.now(clock));

        if (lab.estaAtivo()) {
            laboratorioRepository.buscarAtivoPorBlocoESalaOutroId(lab.getBloco(), lab.getSala(), idLaboratorio)
                    .ifPresent(existing -> {
                        throw LaboratorioConflictHelper.conflictException(existing);
                    });
        }

        Laboratorio salvo = laboratorioRepository.salvar(lab);
        return new LaboratorioAuditableResult(
                LaboratorioResumo.from(salvo, false),
                AcaoAuditoria.UPDATE,
                Map.of("bloco", salvo.getBloco(), "sala", salvo.getSala()));
    }

    public record Command(
            String nomeIdentificacao,
            String bloco,
            String sala,
            String curso,
            Integer capacidadeAlunos) {
    }
}
