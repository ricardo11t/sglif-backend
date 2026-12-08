package ifce.sglif.backend.ordensservico.infrastructure;

import ifce.sglif.backend.ordensservico.domain.BaixaPeca;
import ifce.sglif.backend.ordensservico.domain.BaixaPecaRepository;
import org.springframework.stereotype.Repository;

@Repository
public class BaixaPecaRepositoryAdapter implements BaixaPecaRepository {

    private final BaixaPecaJpaRepository jpaRepository;

    public BaixaPecaRepositoryAdapter(BaixaPecaJpaRepository jpaRepository) {
        this.jpaRepository = jpaRepository;
    }

    @Override
    public BaixaPeca salvar(BaixaPeca baixaPeca) {
        BaixaPecaJpaEntity entity = new BaixaPecaJpaEntity();
        entity.setId(baixaPeca.getId());
        entity.setIdOs(baixaPeca.getIdOs());
        entity.setIdPeca(baixaPeca.getIdPeca());
        entity.setDescricaoPeca(baixaPeca.getDescricaoPeca());
        entity.setQuantidade(baixaPeca.getQuantidade());
        entity.setDataBaixa(baixaPeca.getDataBaixa());
        BaixaPecaJpaEntity saved = jpaRepository.saveAndFlush(entity);
        return BaixaPeca.reconstituir(
                saved.getId(),
                saved.getIdOs(),
                saved.getIdPeca(),
                saved.getDescricaoPeca(),
                saved.getQuantidade(),
                saved.getDataBaixa());
    }
}
