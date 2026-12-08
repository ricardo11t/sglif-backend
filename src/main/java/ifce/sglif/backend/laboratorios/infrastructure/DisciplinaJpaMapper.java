package ifce.sglif.backend.laboratorios.infrastructure;

import ifce.sglif.backend.laboratorios.domain.Disciplina;
import org.springframework.stereotype.Component;

@Component
public class DisciplinaJpaMapper {

    public Disciplina toDomain(DisciplinaJpaEntity entity) {
        return Disciplina.reconstituir(
                entity.getId(),
                entity.getCodigo(),
                entity.getNome(),
                entity.getPeriodoLetivo(),
                entity.getIdDocente(),
                entity.getIdLaboratorio(),
                entity.isAtivo(),
                entity.getDataCadastro());
    }

    public DisciplinaJpaEntity toEntity(Disciplina domain) {
        DisciplinaJpaEntity entity = new DisciplinaJpaEntity();
        entity.setId(domain.getId());
        entity.setCodigo(domain.getCodigo());
        entity.setNome(domain.getNome());
        entity.setPeriodoLetivo(domain.getPeriodoLetivo());
        entity.setIdDocente(domain.getIdDocente());
        entity.setIdLaboratorio(domain.getIdLaboratorio());
        entity.setAtivo(domain.isAtivo());
        entity.setDataCadastro(domain.getDataCadastro());
        return entity;
    }
}
