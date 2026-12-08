package ifce.sglif.backend.laboratorios.infrastructure;

import ifce.sglif.backend.laboratorios.domain.LaboratorioAccessLookupPort;
import java.util.Optional;
import org.springframework.stereotype.Component;

@Component
public class LaboratorioAccessLookupAdapter implements LaboratorioAccessLookupPort {

    private final LaboratorioJpaRepository jpaRepository;

    public LaboratorioAccessLookupAdapter(LaboratorioJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public Optional<LaboratorioInfo> buscarPorId(Long idLaboratorio) {
        if (idLaboratorio == null) {
            return Optional.empty();
        }
        return jpaRepository.findById(idLaboratorio)
                .map(entity -> new LaboratorioInfo(
                        entity.getId(),
                        entity.getNomeIdentificacao(),
                        entity.getBloco(),
                        entity.getSala(),
                        entity.getStatusLaboratorio()));
    }
}
