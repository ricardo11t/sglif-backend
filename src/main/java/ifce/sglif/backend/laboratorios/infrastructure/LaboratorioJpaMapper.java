package ifce.sglif.backend.laboratorios.infrastructure;

import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import org.springframework.stereotype.Component;

@Component
public class LaboratorioJpaMapper {

    public Laboratorio toDomain(LaboratorioJpaEntity entity) {
        return Laboratorio.reconstituir(
                entity.getId(),
                entity.getNomeIdentificacao(),
                entity.getBloco(),
                entity.getSala(),
                entity.getCurso(),
                entity.getCapacidadeAlunos(),
                entity.getStatusLaboratorio(),
                entity.getPrevisaoRetorno(),
                entity.getDataCadastro(),
                entity.getAtualizadoEm(),
                entity.getExcluidoEm());
    }

    public LaboratorioJpaEntity toEntity(Laboratorio domain) {
        LaboratorioJpaEntity entity = new LaboratorioJpaEntity();
        entity.setId(domain.getId());
        entity.setNomeIdentificacao(domain.getNomeIdentificacao());
        entity.setBloco(domain.getBloco());
        entity.setSala(domain.getSala());
        entity.setCurso(domain.getCurso());
        entity.setCapacidadeAlunos(domain.getCapacidadeAlunos());
        entity.setStatusLaboratorio(domain.getStatusLaboratorio());
        entity.setPrevisaoRetorno(domain.getPrevisaoRetorno());
        entity.setDataCadastro(domain.getDataCadastro());
        entity.setAtualizadoEm(domain.getAtualizadoEm());
        entity.setExcluidoEm(domain.getExcluidoEm());
        return entity;
    }
}
