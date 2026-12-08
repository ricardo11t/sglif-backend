package ifce.sglif.backend.laboratorios.infrastructure;

import ifce.sglif.backend.laboratorios.domain.VinculoDocente;
import org.springframework.stereotype.Component;

@Component
public class DocenteLaboratorioJpaMapper {

    public VinculoDocente toDomain(DocenteLaboratorioJpaEntity entity) {
        return VinculoDocente.reconstituir(
                entity.getId(),
                entity.getIdDocente(),
                entity.getIdLaboratorio(),
                entity.getIdDisciplina(),
                entity.getTipoVinculo(),
                entity.isAtivo(),
                entity.getDataInicioAcesso(),
                entity.getDataFimAcesso(),
                entity.getDataVinculo(),
                entity.getExcluidoEm());
    }

    public DocenteLaboratorioJpaEntity toEntity(VinculoDocente domain) {
        DocenteLaboratorioJpaEntity entity = new DocenteLaboratorioJpaEntity();
        entity.setId(domain.getId());
        entity.setIdDocente(domain.getIdDocente());
        entity.setIdLaboratorio(domain.getIdLaboratorio());
        entity.setIdDisciplina(domain.getIdDisciplina());
        entity.setTipoVinculo(domain.getTipoVinculo());
        entity.setAtivo(domain.isAtivo());
        entity.setDataInicioAcesso(domain.getDataInicioAcesso());
        entity.setDataFimAcesso(domain.getDataFimAcesso());
        entity.setDataVinculo(domain.getDataVinculo());
        entity.setExcluidoEm(domain.getExcluidoEm());
        return entity;
    }
}
