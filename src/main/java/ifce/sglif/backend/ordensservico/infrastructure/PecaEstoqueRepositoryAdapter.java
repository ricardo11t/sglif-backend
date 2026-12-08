package ifce.sglif.backend.ordensservico.infrastructure;

import ifce.sglif.backend.ordensservico.domain.PecaEstoque;
import ifce.sglif.backend.ordensservico.domain.PecaEstoqueRepository;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PecaEstoqueRepositoryAdapter implements PecaEstoqueRepository {

    private final PecaEstoqueJpaRepository jpaRepository;
    private final JdbcClient jdbcClient;

    public PecaEstoqueRepositoryAdapter(PecaEstoqueJpaRepository jpaRepository, JdbcClient jdbcClient) {
        this.jpaRepository = jpaRepository;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public PecaEstoque salvar(PecaEstoque peca) {
        PecaEstoqueJpaEntity entity = new PecaEstoqueJpaEntity();
        entity.setId(peca.getId());
        entity.setCodigoSku(peca.getCodigoSku());
        entity.setNomeDescricao(peca.getNomeDescricao());
        entity.setCategoria(peca.getCategoria());
        entity.setQuantidadeDisponivel(peca.getQuantidadeDisponivel());
        entity.setEstoqueMinimo(peca.getEstoqueMinimo());
        entity.setAtivo(peca.isAtivo());
        entity.setDataCadastro(peca.getDataCadastro());
        entity.setAtualizadoEm(peca.getAtualizadoEm());
        entity.setExcluidoEm(peca.getExcluidoEm());
        PecaEstoqueJpaEntity saved = jpaRepository.saveAndFlush(entity);
        return PecaEstoque.reconstituir(
                saved.getId(),
                saved.getCodigoSku(),
                saved.getNomeDescricao(),
                saved.getCategoria(),
                saved.getQuantidadeDisponivel(),
                saved.getEstoqueMinimo(),
                saved.isAtivo(),
                saved.getDataCadastro(),
                saved.getAtualizadoEm(),
                saved.getExcluidoEm());
    }

    @Override
    public Optional<PecaEstoque> buscarPorId(Long idPeca) {
        if (idPeca == null) {
            return Optional.empty();
        }
        return jpaRepository.findById(idPeca).map(saved -> PecaEstoque.reconstituir(
                saved.getId(),
                saved.getCodigoSku(),
                saved.getNomeDescricao(),
                saved.getCategoria(),
                saved.getQuantidadeDisponivel(),
                saved.getEstoqueMinimo(),
                saved.isAtivo(),
                saved.getDataCadastro(),
                saved.getAtualizadoEm(),
                saved.getExcluidoEm()));
    }

    @Override
    public boolean existePorCodigoSku(String codigoSku) {
        if (codigoSku == null || codigoSku.isBlank()) {
            return false;
        }
        return jpaRepository.existsByCodigoSkuIgnoreCase(codigoSku.trim());
    }

    @Override
    public boolean debitarSaldoAtomico(Long idPeca, int quantidade, Instant agora) {
        if (idPeca == null || quantidade < 1) {
            return false;
        }
        int updated = jdbcClient.sql("""
                UPDATE peca_estoque
                SET quantidade_disponivel = quantidade_disponivel - :quantidade,
                    atualizado_em = :agora
                WHERE id_peca = :idPeca
                  AND ativo = TRUE
                  AND quantidade_disponivel >= :quantidade
                """)
                .param("quantidade", quantidade)
                .param("agora", OffsetDateTime.ofInstant(agora, ZoneOffset.UTC))
                .param("idPeca", idPeca)
                .update();
        return updated == 1;
    }
}
