package ifce.sglif.backend.chamados.infrastructure;

import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.chamados.domain.ChamadoRepository;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ChamadoRepositoryAdapter implements ChamadoRepository {

    private final ChamadoJpaRepository jpaRepository;
    private final ChamadoJpaMapper mapper;
    private final JdbcClient jdbcClient;

    public ChamadoRepositoryAdapter(
            ChamadoJpaRepository jpaRepository,
            ChamadoJpaMapper mapper,
            JdbcClient jdbcClient) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public Chamado salvar(Chamado chamado) {
        return mapper.toDomain(jpaRepository.saveAndFlush(mapper.toEntity(chamado)));
    }

    @Override
    public Optional<Chamado> buscarPorId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public boolean existeChamadoManutencaoAbertoParaEquipamento(Long idEquipamento) {
        if (idEquipamento == null) {
            return false;
        }
        Integer exists = jdbcClient.sql("""
                SELECT CASE WHEN EXISTS (
                    SELECT 1 FROM chamado c
                    WHERE c.id_equipamento = :idEquipamento
                      AND c.tipo_chamado = 'MANUTENCAO'
                      AND c.status_chamado IN ('ABERTO', 'EM_ATENDIMENTO', 'AGUARDANDO_INFORMACAO')
                ) THEN 1 ELSE 0 END
                """)
                .param("idEquipamento", idEquipamento)
                .query(Integer.class)
                .single();
        return exists != null && exists == 1;
    }

    @Override
    public Optional<Chamado> buscarMovimentacaoAbertaPorEquipamento(Long idEquipamento) {
        if (idEquipamento == null) {
            return Optional.empty();
        }
        Optional<Long> chamadoId = jdbcClient.sql("""
                SELECT c.id_chamado
                FROM chamado c
                WHERE c.id_equipamento = :idEquipamento
                  AND c.tipo_chamado = 'MOVIMENTACAO'
                  AND c.status_chamado IN ('ABERTO', 'EM_ATENDIMENTO')
                ORDER BY c.data_abertura DESC
                LIMIT 1
                """)
                .param("idEquipamento", idEquipamento)
                .query(Long.class)
                .optional();
        return chamadoId.flatMap(this::buscarPorId);
    }
}
