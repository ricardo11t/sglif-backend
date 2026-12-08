package ifce.sglif.backend.chamados.infrastructure;

import ifce.sglif.backend.chamados.domain.Chamado;
import org.springframework.stereotype.Component;

@Component
public class ChamadoJpaMapper {

    public ChamadoJpaEntity toEntity(Chamado domain) {
        ChamadoJpaEntity entity = new ChamadoJpaEntity();
        entity.setId(domain.getId());
        entity.setProtocolo(domain.getProtocolo());
        entity.setCategoriaProblema(domain.getCategoriaProblema());
        entity.setIdDocentePresente(domain.getIdDocentePresente());
        entity.setIdSolicitante(domain.getIdSolicitante());
        entity.setIdTecnicoAtribuido(domain.getIdTecnicoAtribuido());
        entity.setIdLabOrigem(domain.getIdLabOrigem());
        entity.setIdLabDestino(domain.getIdLabDestino());
        entity.setIdEquipamento(domain.getIdEquipamento());
        entity.setTipoChamado(domain.getTipoChamado());
        entity.setPrioridade(domain.getPrioridade());
        entity.setStatusChamado(domain.getStatusChamado());
        entity.setDescricaoJustificativa(domain.getDescricaoJustificativa());
        entity.setMotivoCancelamento(domain.getMotivoCancelamento());
        entity.setPeriodoAcessoInicio(domain.getPeriodoAcessoInicio());
        entity.setPeriodoAcessoFim(domain.getPeriodoAcessoFim());
        entity.setDataAbertura(domain.getDataAbertura());
        entity.setDataTriagem(domain.getDataTriagem());
        entity.setDataFechamento(domain.getDataFechamento());
        entity.setAtualizadoEm(domain.getAtualizadoEm());
        return entity;
    }

    public Chamado toDomain(ChamadoJpaEntity entity) {
        return Chamado.reconstituir(
                entity.getId(),
                entity.getProtocolo(),
                entity.getCategoriaProblema(),
                entity.getIdDocentePresente(),
                entity.getIdSolicitante(),
                entity.getIdTecnicoAtribuido(),
                entity.getIdLabOrigem(),
                entity.getIdLabDestino(),
                entity.getIdEquipamento(),
                entity.getTipoChamado(),
                entity.getPrioridade(),
                entity.getStatusChamado(),
                entity.getDescricaoJustificativa(),
                entity.getMotivoCancelamento(),
                entity.getPeriodoAcessoInicio(),
                entity.getPeriodoAcessoFim(),
                entity.getDataAbertura(),
                entity.getDataTriagem(),
                entity.getDataFechamento(),
                entity.getAtualizadoEm());
    }
}
