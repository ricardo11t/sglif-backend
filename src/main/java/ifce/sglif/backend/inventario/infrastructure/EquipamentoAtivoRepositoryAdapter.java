package ifce.sglif.backend.inventario.infrastructure;

import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.EquipamentoView;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
import ifce.sglif.backend.shared.domain.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class EquipamentoAtivoRepositoryAdapter implements EquipamentoAtivoRepository {

    private static final String BASE_SELECT = """
            SELECT e.id_equipamento,
                   e.id_laboratorio,
                   l.nome_identificacao AS laboratorio_nome,
                   l.bloco AS laboratorio_bloco,
                   l.sala AS laboratorio_sala,
                   e.numero_patrimonio,
                   e.tag_interna,
                   e.categoria,
                   e.fabricante_modelo,
                   e.status_operacional,
                   EXISTS (
                       SELECT 1 FROM ordem_servico os
                       JOIN chamado c ON c.id_chamado = os.id_chamado
                       WHERE c.id_equipamento = e.id_equipamento
                         AND os.status_reparo IN ('EM_REPARO', 'AGUARDANDO_PECA')
                   ) AS possui_os_aberta,
                   mov.id_chamado AS id_chamado_movimentacao_ativa,
                   mov.protocolo AS protocolo_movimentacao_ativa,
                   e.data_cadastro,
                   e.atualizado_em,
                   e.excluido_em
            FROM equipamento_ativo e
            JOIN laboratorio l ON l.id_laboratorio = e.id_laboratorio
            LEFT JOIN LATERAL (
                SELECT c.id_chamado, c.protocolo
                FROM chamado c
                WHERE c.id_equipamento = e.id_equipamento
                  AND c.tipo_chamado = 'MOVIMENTACAO'
                  AND c.status_chamado IN ('ABERTO', 'EM_ATENDIMENTO')
                ORDER BY c.data_abertura DESC
                LIMIT 1
            ) mov ON TRUE
            """;

    private final EquipamentoAtivoJpaRepository jpaRepository;
    private final EquipamentoAtivoJpaMapper mapper;
    private final JdbcClient jdbcClient;

    public EquipamentoAtivoRepositoryAdapter(
            EquipamentoAtivoJpaRepository jpaRepository,
            EquipamentoAtivoJpaMapper mapper,
            JdbcClient jdbcClient) {
        this.jpaRepository = jpaRepository;
        this.mapper = mapper;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public EquipamentoAtivo salvar(EquipamentoAtivo equipamento) {
        return mapper.toDomain(jpaRepository.saveAndFlush(mapper.toEntity(equipamento)));
    }

    @Override
    public List<EquipamentoAtivo> salvarTodos(Collection<EquipamentoAtivo> equipamentos) {
        List<EquipamentoAtivoJpaEntity> entities = equipamentos.stream()
                .map(mapper::toEntity)
                .toList();
        return jpaRepository.saveAllAndFlush(entities).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<EquipamentoAtivo> buscarPorId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return jpaRepository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<EquipamentoAtivo> buscarTodosPorIds(Collection<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return jpaRepository.findByIdIn(ids).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public boolean existePorNumeroPatrimonio(String numeroPatrimonio) {
        if (numeroPatrimonio == null) {
            return false;
        }
        return jpaRepository.existsByNumeroPatrimonio(numeroPatrimonio);
    }

    @Override
    public boolean existePorNumeroPatrimonioOutroId(String numeroPatrimonio, Long idIgnorado) {
        if (numeroPatrimonio == null) {
            return false;
        }
        return jpaRepository.existsByNumeroPatrimonioAndIdNot(numeroPatrimonio, idIgnorado);
    }

    @Override
    public boolean possuiOrdemServicoAberta(Long idEquipamento) {
        if (idEquipamento == null) {
            return false;
        }
        Integer exists = jdbcClient.sql("""
                SELECT CASE WHEN EXISTS (
                    SELECT 1 FROM ordem_servico os
                    JOIN chamado c ON c.id_chamado = os.id_chamado
                    WHERE c.id_equipamento = :idEquipamento
                      AND os.status_reparo IN ('EM_REPARO', 'AGUARDANDO_PECA')
                ) THEN 1 ELSE 0 END
                """)
                .param("idEquipamento", idEquipamento)
                .query(Integer.class)
                .single();
        return exists != null && exists == 1;
    }

    @Override
    public PageResult<EquipamentoView> listarPaginado(
            Long idLaboratorio,
            StatusOperacionalEquipamento statusOperacional,
            String categoria,
            String busca,
            boolean incluirInativos,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (idLaboratorio != null) {
            where.append(" AND e.id_laboratorio = :idLaboratorio ");
            params.put("idLaboratorio", idLaboratorio);
        }
        if (statusOperacional != null) {
            where.append(" AND e.status_operacional = :statusOperacional ");
            params.put("statusOperacional", statusOperacional.name());
        } else if (!incluirInativos) {
            where.append(" AND e.status_operacional <> 'INATIVO' ");
        }
        if (categoria != null && !categoria.isBlank()) {
            where.append(" AND LOWER(TRIM(e.categoria)) = LOWER(TRIM(:categoria)) ");
            params.put("categoria", categoria);
        }
        if (busca != null && !busca.isBlank()) {
            where.append("""
                     AND (LOWER(COALESCE(e.numero_patrimonio, '')) LIKE :busca
                       OR LOWER(COALESCE(e.tag_interna, '')) LIKE :busca
                       OR LOWER(e.categoria) LIKE :busca
                       OR LOWER(COALESCE(e.fabricante_modelo, '')) LIKE :busca)
                    """);
            params.put("busca", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }

        long totalElements = jdbcClient.sql("SELECT COUNT(*) FROM equipamento_ativo e " + where)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String sql = BASE_SELECT + where + """
                ORDER BY e.id_equipamento DESC
                LIMIT :limit OFFSET :offset
                """;

        List<EquipamentoView> content = jdbcClient.sql(sql)
                .params(pageParams)
                .query((rs, rowNum) -> mapView(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    @Override
    public Optional<EquipamentoView> buscarDetalhePorId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return jdbcClient.sql(BASE_SELECT + " WHERE e.id_equipamento = :id ")
                .param("id", id)
                .query((rs, rowNum) -> mapView(rs))
                .optional();
    }

    @Override
    public List<EquipamentoAtivo> listarAtivosNaoBaixadosPorLaboratorio(Long idLaboratorio) {
        if (idLaboratorio == null) {
            return List.of();
        }
        return jpaRepository.findByIdLaboratorioAndStatusOperacionalNotOrderByCategoriaAscIdAsc(
                        idLaboratorio, StatusOperacionalEquipamento.INATIVO).stream()
                .map(mapper::toDomain)
                .toList();
    }

    private EquipamentoView mapView(ResultSet rs) throws SQLException {
        OffsetDateTime dataCadastro = rs.getObject("data_cadastro", OffsetDateTime.class);
        OffsetDateTime atualizadoEm = rs.getObject("atualizado_em", OffsetDateTime.class);
        OffsetDateTime excluidoEm = rs.getObject("excluido_em", OffsetDateTime.class);
        return new EquipamentoView(
                rs.getLong("id_equipamento"),
                rs.getLong("id_laboratorio"),
                rs.getString("laboratorio_nome"),
                rs.getString("laboratorio_bloco"),
                rs.getString("laboratorio_sala"),
                rs.getString("numero_patrimonio"),
                rs.getString("tag_interna"),
                rs.getString("categoria"),
                rs.getString("fabricante_modelo"),
                StatusOperacionalEquipamento.valueOf(rs.getString("status_operacional")),
                rs.getBoolean("possui_os_aberta"),
                rs.getObject("id_chamado_movimentacao_ativa", Long.class),
                rs.getString("protocolo_movimentacao_ativa"),
                dataCadastro != null ? dataCadastro.toInstant() : null,
                atualizadoEm != null ? atualizadoEm.toInstant() : null,
                excluidoEm != null ? excluidoEm.toInstant() : null);
    }
}
