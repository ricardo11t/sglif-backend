package ifce.sglif.backend.ordensservico.infrastructure;

import ifce.sglif.backend.ordensservico.domain.OrdemServico;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoPausa;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoRepository;
import java.util.Optional;
import org.springframework.stereotype.Repository;

@Repository
public class OrdemServicoRepositoryAdapter implements OrdemServicoRepository {

    private final OrdemServicoJpaRepository osJpaRepository;
    private final OrdemServicoPausaJpaRepository pausaJpaRepository;

    public OrdemServicoRepositoryAdapter(
            OrdemServicoJpaRepository osJpaRepository,
            OrdemServicoPausaJpaRepository pausaJpaRepository) {
        this.osJpaRepository = osJpaRepository;
        this.pausaJpaRepository = pausaJpaRepository;
    }

    @Override
    public OrdemServico salvar(OrdemServico os) {
        OrdemServicoJpaEntity entity = new OrdemServicoJpaEntity();
        entity.setId(os.getId());
        entity.setIdChamado(os.getIdChamado());
        entity.setIdTecnico(os.getIdTecnico());
        entity.setDiagnosticoTecnico(os.getDiagnosticoTecnico());
        entity.setStatusReparo(os.getStatusReparo());
        entity.setDataInicio(os.getDataInicio());
        entity.setPausaIniciadaEm(os.getPausaIniciadaEm());
        entity.setTempoPausadoSegundos(os.getTempoPausadoSegundos());
        entity.setDataFim(os.getDataFim());
        entity.setAtualizadoEm(os.getAtualizadoEm());
        return toDomain(osJpaRepository.saveAndFlush(entity));
    }

    @Override
    public Optional<OrdemServico> buscarPorId(Long idOs) {
        if (idOs == null) {
            return Optional.empty();
        }
        return osJpaRepository.findById(idOs).map(this::toDomain);
    }

    @Override
    public Optional<OrdemServico> buscarPorChamadoId(Long idChamado) {
        if (idChamado == null) {
            return Optional.empty();
        }
        return osJpaRepository.findByIdChamado(idChamado).map(this::toDomain);
    }

    @Override
    public boolean existePorChamadoId(Long idChamado) {
        if (idChamado == null) {
            return false;
        }
        return osJpaRepository.existsByIdChamado(idChamado);
    }

    @Override
    public OrdemServicoPausa salvarPausa(OrdemServicoPausa pausa) {
        OrdemServicoPausaJpaEntity entity = new OrdemServicoPausaJpaEntity();
        entity.setId(pausa.getId());
        entity.setIdOs(pausa.getIdOs());
        entity.setMotivo(pausa.getMotivo());
        entity.setInicioPausa(pausa.getInicioPausa());
        entity.setFimPausa(pausa.getFimPausa());
        OrdemServicoPausaJpaEntity saved = pausaJpaRepository.saveAndFlush(entity);
        return OrdemServicoPausa.reconstituir(
                saved.getId(),
                saved.getIdOs(),
                saved.getMotivo(),
                saved.getInicioPausa(),
                saved.getFimPausa());
    }

    @Override
    public Optional<OrdemServicoPausa> buscarPausaEmAbertoPorOs(Long idOs) {
        if (idOs == null) {
            return Optional.empty();
        }
        return pausaJpaRepository.findFirstByIdOsAndFimPausaIsNullOrderByInicioPausaDesc(idOs)
                .map(saved -> OrdemServicoPausa.reconstituir(
                        saved.getId(),
                        saved.getIdOs(),
                        saved.getMotivo(),
                        saved.getInicioPausa(),
                        saved.getFimPausa()));
    }

    private OrdemServico toDomain(OrdemServicoJpaEntity e) {
        return OrdemServico.reconstituir(
                e.getId(),
                e.getIdChamado(),
                e.getIdTecnico(),
                e.getDiagnosticoTecnico(),
                e.getStatusReparo(),
                e.getDataInicio(),
                e.getPausaIniciadaEm(),
                e.getTempoPausadoSegundos(),
                e.getDataFim(),
                e.getAtualizadoEm());
    }
}
