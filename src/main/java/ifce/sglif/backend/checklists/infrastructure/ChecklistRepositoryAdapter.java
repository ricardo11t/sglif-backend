package ifce.sglif.backend.checklists.infrastructure;

import ifce.sglif.backend.checklists.domain.ChecklistAfericao;
import ifce.sglif.backend.checklists.domain.ChecklistDetalheView;
import ifce.sglif.backend.checklists.domain.ChecklistItem;
import ifce.sglif.backend.checklists.domain.ChecklistItemDetalheView;
import ifce.sglif.backend.checklists.domain.ChecklistRepository;
import ifce.sglif.backend.checklists.domain.ChecklistResumoView;
import ifce.sglif.backend.checklists.domain.StatusItemChecklist;
import ifce.sglif.backend.shared.domain.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ChecklistRepositoryAdapter implements ChecklistRepository {

    private static final String BASE_SELECT = """
            SELECT ca.id_checklist,
                   ca.id_laboratorio,
                   l.nome_identificacao AS laboratorio_nome,
                   l.bloco AS laboratorio_bloco,
                   l.sala AS laboratorio_sala,
                   ca.id_responsavel,
                   u.nome_completo AS responsavel_nome,
                   ca.data_hora_checklist,
                   ca.observacoes_gerais,
                   COALESCE(agg.total_itens, 0) AS total_itens,
                   COALESCE(agg.total_operacionais, 0) AS total_operacionais,
                   COALESCE(agg.total_defeitos, 0) AS total_defeitos,
                   COALESCE(agg.total_ausentes, 0) AS total_ausentes
            FROM checklist_afericao ca
            JOIN laboratorio l ON l.id_laboratorio = ca.id_laboratorio
            JOIN usuario u ON u.id_usuario = ca.id_responsavel
            LEFT JOIN LATERAL (
                SELECT COUNT(*) AS total_itens,
                       COUNT(*) FILTER (WHERE ci.status_avaliado = 'OPERACIONAL') AS total_operacionais,
                       COUNT(*) FILTER (WHERE ci.status_avaliado = 'COM_DEFEITO') AS total_defeitos,
                       COUNT(*) FILTER (WHERE ci.status_avaliado = 'AUSENTE') AS total_ausentes
                FROM checklist_item ci
                WHERE ci.id_checklist = ca.id_checklist
            ) agg ON TRUE
            """;

    private final ChecklistAfericaoJpaRepository checklistJpaRepository;
    private final ChecklistItemJpaRepository itemJpaRepository;
    private final JdbcClient jdbcClient;

    public ChecklistRepositoryAdapter(
            ChecklistAfericaoJpaRepository checklistJpaRepository,
            ChecklistItemJpaRepository itemJpaRepository,
            JdbcClient jdbcClient) {
        this.checklistJpaRepository = checklistJpaRepository;
        this.itemJpaRepository = itemJpaRepository;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public ChecklistAfericao salvar(ChecklistAfericao checklist) {
        ChecklistAfericaoJpaEntity entity = new ChecklistAfericaoJpaEntity();
        entity.setId(checklist.getId());
        entity.setIdLaboratorio(checklist.getIdLaboratorio());
        entity.setIdResponsavel(checklist.getIdResponsavel());
        entity.setDataHoraChecklist(checklist.getDataHoraChecklist());
        entity.setObservacoesGerais(checklist.getObservacoesGerais());

        ChecklistAfericaoJpaEntity savedHeader = checklistJpaRepository.saveAndFlush(entity);

        List<ChecklistItemJpaEntity> itemEntities = checklist.getItens().stream()
                .map(item -> {
                    ChecklistItemJpaEntity itemEntity = new ChecklistItemJpaEntity();
                    itemEntity.setId(item.getId());
                    itemEntity.setIdChecklist(savedHeader.getId());
                    itemEntity.setIdEquipamento(item.getIdEquipamento());
                    itemEntity.setStatusAvaliado(item.getStatusAvaliado());
                    itemEntity.setObservacaoTecnica(item.getObservacaoTecnica());
                    return itemEntity;
                })
                .toList();

        List<ChecklistItem> savedItens = itemJpaRepository.saveAllAndFlush(itemEntities).stream()
                .map(e -> ChecklistItem.reconstituir(
                        e.getId(),
                        e.getIdEquipamento(),
                        e.getStatusAvaliado(),
                        e.getObservacaoTecnica()))
                .toList();

        return ChecklistAfericao.reconstituir(
                savedHeader.getId(),
                savedHeader.getIdLaboratorio(),
                savedHeader.getIdResponsavel(),
                savedHeader.getDataHoraChecklist(),
                savedHeader.getObservacoesGerais(),
                savedItens);
    }

    @Override
    public Optional<ChecklistAfericao> buscarPorId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return checklistJpaRepository.findById(id).map(header -> {
            List<ChecklistItem> itens = itemJpaRepository.findByIdChecklistOrderByIdAsc(header.getId()).stream()
                    .map(e -> ChecklistItem.reconstituir(
                            e.getId(),
                            e.getIdEquipamento(),
                            e.getStatusAvaliado(),
                            e.getObservacaoTecnica()))
                    .toList();
            return ChecklistAfericao.reconstituir(
                    header.getId(),
                    header.getIdLaboratorio(),
                    header.getIdResponsavel(),
                    header.getDataHoraChecklist(),
                    header.getObservacoesGerais(),
                    itens);
        });
    }

    @Override
    public PageResult<ChecklistResumoView> listarPaginado(
            Long idLaboratorio,
            Instant dataInicio,
            Instant dataFim,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (idLaboratorio != null) {
            where.append(" AND ca.id_laboratorio = :idLaboratorio ");
            params.put("idLaboratorio", idLaboratorio);
        }
        if (dataInicio != null) {
            where.append(" AND ca.data_hora_checklist >= :dataInicio ");
            params.put("dataInicio", OffsetDateTime.ofInstant(dataInicio, ZoneOffset.UTC));
        }
        if (dataFim != null) {
            where.append(" AND ca.data_hora_checklist <= :dataFim ");
            params.put("dataFim", OffsetDateTime.ofInstant(dataFim, ZoneOffset.UTC));
        }

        long totalElements = jdbcClient.sql("SELECT COUNT(*) FROM checklist_afericao ca " + where)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String sql = BASE_SELECT + where + """
                ORDER BY ca.data_hora_checklist DESC, ca.id_checklist DESC
                LIMIT :limit OFFSET :offset
                """;

        List<ChecklistResumoView> content = jdbcClient.sql(sql)
                .params(pageParams)
                .query((rs, rowNum) -> mapResumo(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    @Override
    public Optional<ChecklistDetalheView> buscarDetalhePorId(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        Optional<ChecklistResumoView> resumoOpt = jdbcClient.sql(BASE_SELECT + " WHERE ca.id_checklist = :id ")
                .param("id", id)
                .query((rs, rowNum) -> mapResumo(rs))
                .optional();

        if (resumoOpt.isEmpty()) {
            return Optional.empty();
        }

        ChecklistResumoView resumo = resumoOpt.get();
        List<ChecklistItemDetalheView> itens = jdbcClient.sql("""
                SELECT ci.id_item_checklist,
                       ci.id_equipamento,
                       e.numero_patrimonio,
                       e.tag_interna,
                       e.categoria AS categoria_equipamento,
                       e.fabricante_modelo,
                       ci.status_avaliado,
                       ci.observacao_tecnica
                FROM checklist_item ci
                JOIN equipamento_ativo e ON e.id_equipamento = ci.id_equipamento
                WHERE ci.id_checklist = :id
                ORDER BY ci.id_item_checklist ASC
                """)
                .param("id", id)
                .query((rs, rowNum) -> new ChecklistItemDetalheView(
                        rs.getLong("id_item_checklist"),
                        rs.getLong("id_equipamento"),
                        rs.getString("numero_patrimonio"),
                        rs.getString("tag_interna"),
                        rs.getString("categoria_equipamento"),
                        rs.getString("fabricante_modelo"),
                        StatusItemChecklist.valueOf(rs.getString("status_avaliado")),
                        rs.getString("observacao_tecnica")))
                .list();

        return Optional.of(new ChecklistDetalheView(
                resumo.id(),
                resumo.idLaboratorio(),
                resumo.laboratorioNome(),
                resumo.laboratorioBloco(),
                resumo.laboratorioSala(),
                resumo.idResponsavel(),
                resumo.responsavelNome(),
                resumo.dataHoraChecklist(),
                resumo.observacoesGerais(),
                resumo.totalItens(),
                resumo.totalOperacionais(),
                resumo.totalDefeitos(),
                resumo.totalAusentes(),
                itens));
    }

    private ChecklistResumoView mapResumo(ResultSet rs) throws SQLException {
        OffsetDateTime dataHora = rs.getObject("data_hora_checklist", OffsetDateTime.class);
        return new ChecklistResumoView(
                rs.getLong("id_checklist"),
                rs.getLong("id_laboratorio"),
                rs.getString("laboratorio_nome"),
                rs.getString("laboratorio_bloco"),
                rs.getString("laboratorio_sala"),
                rs.getLong("id_responsavel"),
                rs.getString("responsavel_nome"),
                dataHora != null ? dataHora.toInstant() : null,
                rs.getString("observacoes_gerais"),
                rs.getInt("total_itens"),
                rs.getInt("total_operacionais"),
                rs.getInt("total_defeitos"),
                rs.getInt("total_ausentes"));
    }
}
