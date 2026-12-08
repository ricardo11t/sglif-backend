package ifce.sglif.backend.inventario.infrastructure;

import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import org.springframework.stereotype.Component;

@Component
public class EquipamentoAtivoJpaMapper {

    public EquipamentoAtivoJpaEntity toEntity(EquipamentoAtivo domain) {
        EquipamentoAtivoJpaEntity entity = new EquipamentoAtivoJpaEntity();
        entity.setId(domain.getId());
        entity.setIdLaboratorio(domain.getIdLaboratorio());
        entity.setNumeroPatrimonio(domain.getNumeroPatrimonio());
        entity.setTagInterna(domain.getTagInterna());
        entity.setCategoria(domain.getCategoria());
        entity.setFabricanteModelo(domain.getFabricanteModelo());
        entity.setStatusOperacional(domain.getStatusOperacional());
        entity.setDataCadastro(domain.getDataCadastro());
        entity.setAtualizadoEm(domain.getAtualizadoEm());
        entity.setExcluidoEm(domain.getExcluidoEm());
        return entity;
    }

    public EquipamentoAtivo toDomain(EquipamentoAtivoJpaEntity entity) {
        return EquipamentoAtivo.reconstituir(
                entity.getId(),
                entity.getIdLaboratorio(),
                entity.getNumeroPatrimonio(),
                entity.getTagInterna(),
                entity.getCategoria(),
                entity.getFabricanteModelo(),
                entity.getStatusOperacional(),
                entity.getDataCadastro(),
                entity.getAtualizadoEm(),
                entity.getExcluidoEm());
    }
}
