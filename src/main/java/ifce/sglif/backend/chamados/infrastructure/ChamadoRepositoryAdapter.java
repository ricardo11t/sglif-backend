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
    public Optional<String> buscarProtocoloAtivoPorEquipamento(Long idEquipamento) {
        if (idEquipamento == null) {
            return Optional.empty();
        }
        return jdbcClient.sql("""
                SELECT c.protocolo
                FROM chamado c
                WHERE c.id_equipamento = :idEquipamento
                  AND c.tipo_chamado IN ('MANUTENCAO', 'MOVIMENTACAO')
                  AND c.status_chamado IN ('ABERTO', 'EM_ATENDIMENTO', 'AGUARDANDO_INFORMACAO')
                ORDER BY CASE WHEN c.tipo_chamado = 'MANUTENCAO' THEN 0 ELSE 1 END,
                         c.data_abertura DESC
                LIMIT 1
                """)
                .param("idEquipamento", idEquipamento)
                .query(String.class)
                .optional();
    }

    @Override
    public boolean possuiOrdemServicoVinculada(Long idChamado) {
        if (idChamado == null) {
            return false;
        }
        Integer exists = jdbcClient.sql("""
                SELECT CASE WHEN EXISTS (
                    SELECT 1 FROM ordem_servico os
                    WHERE os.id_chamado = :idChamado
                ) THEN 1 ELSE 0 END
                """)
                .param("idChamado", idChamado)
                .query(Integer.class)
                .single();
        return exists != null && exists == 1;
    }

    @Override
    public Optional<String> buscarProtocoloSolicitacaoAcessoAtiva(Long idDocente, Long idLaboratorio) {
        if (idDocente == null || idLaboratorio == null) {
            return Optional.empty();
        }
        return jdbcClient.sql("""
                SELECT c.protocolo
                FROM chamado c
                WHERE c.id_solicitante = :idDocente
                  AND c.id_lab_origem = :idLaboratorio
                  AND c.tipo_chamado = 'SOLICITACAO_ACESSO'
                  AND c.status_chamado IN ('ABERTO', 'EM_ATENDIMENTO', 'AGUARDANDO_INFORMACAO')
                ORDER BY c.data_abertura DESC
                LIMIT 1
                """)
                .param("idDocente", idDocente)
                .param("idLaboratorio", idLaboratorio)
                .query(String.class)
                .optional();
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
