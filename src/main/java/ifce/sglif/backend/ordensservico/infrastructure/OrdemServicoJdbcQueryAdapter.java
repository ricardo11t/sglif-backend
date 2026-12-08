package ifce.sglif.backend.ordensservico.infrastructure;

import ifce.sglif.backend.ordensservico.domain.BaixaPecaView;
import ifce.sglif.backend.ordensservico.domain.OrdemServico;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoDetalheView;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoPausa;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoPausaView;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoQueryPort;
import ifce.sglif.backend.ordensservico.domain.OrdemServicoResumoView;
import ifce.sglif.backend.ordensservico.domain.StatusReparo;
import ifce.sglif.backend.shared.domain.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class OrdemServicoJdbcQueryAdapter implements OrdemServicoQueryPort {

    private static final String BASE_SELECT = """
            SELECT os.id_os,
                   os.id_chamado,
                   c.protocolo AS protocolo_chamado,
                   c.categoria_problema,
                   c.prioridade AS prioridade_chamado,
                   c.status_chamado,
                   c.descricao_justificativa AS descricao_chamado,
                   c.id_lab_origem AS id_laboratorio,
                   l.nome_identificacao AS laboratorio_nome,
                   l.bloco AS laboratorio_bloco,
                   l.sala AS laboratorio_sala,
                   c.id_equipamento,
                   e.numero_patrimonio AS equipamento_patrimonio,
                   e.tag_interna AS equipamento_tag_interna,
                   e.categoria AS equipamento_categoria,
                   e.fabricante_modelo AS equipamento_modelo,
                   e.status_operacional AS equipamento_status_operacional,
                   us.nome_completo AS solicitante_nome,
                   ud.nome_completo AS docente_presente_nome,
                   os.id_tecnico,
                   ut.nome_completo AS tecnico_nome,
                   os.diagnostico_tecnico,
                   os.status_reparo,
                   os.data_inicio,
                   os.pausa_iniciada_em,
                   os.tempo_pausado_segundos,
                   os.data_fim,
                   os.atualizado_em
            FROM ordem_servico os
            JOIN chamado c ON c.id_chamado = os.id_chamado
            JOIN laboratorio l ON l.id_laboratorio = c.id_lab_origem
            LEFT JOIN equipamento_ativo e ON e.id_equipamento = c.id_equipamento
            JOIN usuario us ON us.id_usuario = c.id_solicitante
            LEFT JOIN usuario ud ON ud.id_usuario = c.id_docente_presente
            JOIN usuario ut ON ut.id_usuario = os.id_tecnico
            """;

    private final JdbcClient jdbcClient;

    public OrdemServicoJdbcQueryAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public PageResult<OrdemServicoResumoView> listarPaginado(
            StatusReparo statusReparo,
            Long idTecnico,
            Long idLaboratorio,
            String busca,
            Instant referenciaAgora,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (statusReparo != null) {
            where.append(" AND os.status_reparo = :statusReparo ");
            params.put("statusReparo", statusReparo.name());
        }
        if (idTecnico != null) {
            where.append(" AND os.id_tecnico = :idTecnico ");
            params.put("idTecnico", idTecnico);
        }
        if (idLaboratorio != null) {
            where.append(" AND c.id_lab_origem = :idLaboratorio ");
            params.put("idLaboratorio", idLaboratorio);
        }
        if (busca != null && !busca.isBlank()) {
            where.append("""
                     AND (LOWER(c.protocolo) LIKE :busca
                          OR LOWER(l.nome_identificacao) LIKE :busca
                          OR LOWER(ut.nome_completo) LIKE :busca
                          OR LOWER(COALESCE(os.diagnostico_tecnico, '')) LIKE :busca
                          OR LOWER(COALESCE(e.numero_patrimonio, '')) LIKE :busca
                          OR LOWER(COALESCE(e.tag_interna, '')) LIKE :busca)
                    """);
            params.put("busca", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }

        String countSql = """
                SELECT COUNT(*)
                FROM ordem_servico os
                JOIN chamado c ON c.id_chamado = os.id_chamado
                JOIN laboratorio l ON l.id_laboratorio = c.id_lab_origem
                LEFT JOIN equipamento_ativo e ON e.id_equipamento = c.id_equipamento
                JOIN usuario ut ON ut.id_usuario = os.id_tecnico
                """ + where;

        long totalElements = jdbcClient.sql(countSql)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String listSql = BASE_SELECT + where + """
                ORDER BY CASE os.status_reparo
                             WHEN 'EM_REPARO' THEN 0
                             WHEN 'AGUARDANDO_PECA' THEN 1
                             ELSE 2
                         END,
                         CASE c.prioridade
                             WHEN 'CRITICA' THEN 0
                             WHEN 'ALTA' THEN 1
                             WHEN 'MEDIA' THEN 2
                             ELSE 3
                         END,
                         os.data_inicio DESC,
                         os.id_os DESC
                LIMIT :limit OFFSET :offset
                """;

        List<OrdemServicoResumoView> content = jdbcClient.sql(listSql)
                .params(pageParams)
                .query((rs, rowNum) -> mapResumo(rs, referenciaAgora))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    @Override
    public Optional<OrdemServicoDetalheView> buscarDetalhePorId(Long idOs, Instant referenciaAgora) {
        if (idOs == null) {
            return Optional.empty();
        }
        Optional<OrdemServicoDetalheView> baseOpt = jdbcClient.sql(BASE_SELECT + " WHERE os.id_os = :idOs ")
                .param("idOs", idOs)
                .query((rs, rowNum) -> mapDetalheSemListas(rs, referenciaAgora))
                .optional();
        if (baseOpt.isEmpty()) {
            return Optional.empty();
        }

        List<OrdemServicoPausaView> pausas = listarPausasPorOs(idOs, referenciaAgora);
        List<BaixaPecaView> baixas = listarBaixasPorOs(idOs);
        OrdemServicoDetalheView b = baseOpt.get();
        return Optional.of(new OrdemServicoDetalheView(
                b.id(),
                b.idChamado(),
                b.protocoloChamado(),
                b.categoriaProblema(),
                b.prioridadeChamado(),
                b.statusChamado(),
                b.descricaoChamado(),
                b.idLaboratorio(),
                b.laboratorioNome(),
                b.laboratorioBloco(),
                b.laboratorioSala(),
                b.idEquipamento(),
                b.equipamentoPatrimonio(),
                b.equipamentoTagInterna(),
                b.equipamentoCategoria(),
                b.equipamentoModelo(),
                b.equipamentoStatusOperacional(),
                b.solicitanteNome(),
                b.docentePresenteNome(),
                b.idTecnico(),
                b.tecnicoNome(),
                b.diagnosticoTecnico(),
                b.statusReparo(),
                b.dataInicio(),
                b.pausaIniciadaEm(),
                b.tempoPausadoSegundos(),
                b.tempoBrutoSegundos(),
                b.tempoPausadoTotalSegundos(),
                b.tempoLiquidoReparoSegundos(),
                b.dataFim(),
                b.atualizadoEm(),
                pausas,
                baixas));
    }

    private List<OrdemServicoPausaView> listarPausasPorOs(Long idOs, Instant referenciaAgora) {
        String sql = """
                SELECT p.id_pausa,
                       p.id_os,
                       p.motivo,
                       p.inicio_pausa,
                       p.fim_pausa
                FROM ordem_servico_pausa p
                WHERE p.id_os = :idOs
                ORDER BY p.inicio_pausa DESC, p.id_pausa DESC
                """;
        return jdbcClient.sql(sql)
                .param("idOs", idOs)
                .query((rs, rowNum) -> {
                    Instant inicio = toInstant(rs, "inicio_pausa");
                    Instant fim = toInstant(rs, "fim_pausa");
                    long duracao = OrdemServicoPausa.reconstituir(
                            rs.getLong("id_pausa"),
                            rs.getLong("id_os"),
                            rs.getString("motivo"),
                            inicio,
                            fim).calcularDuracaoSegundos(referenciaAgora);
                    return new OrdemServicoPausaView(
                            rs.getLong("id_pausa"),
                            rs.getLong("id_os"),
                            rs.getString("motivo"),
                            inicio,
                            fim,
                            duracao);
                })
                .list();
    }

    private List<BaixaPecaView> listarBaixasPorOs(Long idOs) {
        String sql = """
                SELECT bp.id_baixa_peca,
                       bp.id_os,
                       bp.id_peca,
                       pe.codigo_sku,
                       bp.descricao_peca,
                       bp.quantidade,
                       bp.data_baixa
                FROM baixa_peca bp
                LEFT JOIN peca_estoque pe ON pe.id_peca = bp.id_peca
                WHERE bp.id_os = :idOs
                ORDER BY bp.data_baixa DESC, bp.id_baixa_peca DESC
                """;
        return jdbcClient.sql(sql)
                .param("idOs", idOs)
                .query((rs, rowNum) -> new BaixaPecaView(
                        rs.getLong("id_baixa_peca"),
                        rs.getLong("id_os"),
                        rs.getObject("id_peca", Long.class),
                        rs.getString("codigo_sku"),
                        rs.getString("descricao_peca"),
                        rs.getInt("quantidade"),
                        toInstant(rs, "data_baixa")))
                .list();
    }

    private OrdemServicoResumoView mapResumo(ResultSet rs, Instant referenciaAgora) throws SQLException {
        OrdemServico domain = buildDomainForMetrics(rs);
        return new OrdemServicoResumoView(
                domain.getId(),
                domain.getIdChamado(),
                rs.getString("protocolo_chamado"),
                rs.getString("categoria_problema"),
                rs.getString("prioridade_chamado"),
                rs.getString("status_chamado"),
                rs.getLong("id_laboratorio"),
                rs.getString("laboratorio_nome"),
                rs.getString("laboratorio_bloco"),
                rs.getString("laboratorio_sala"),
                rs.getObject("id_equipamento", Long.class),
                rs.getString("equipamento_patrimonio"),
                rs.getString("equipamento_tag_interna"),
                rs.getString("equipamento_categoria"),
                domain.getIdTecnico(),
                rs.getString("tecnico_nome"),
                domain.getStatusReparo(),
                domain.getDataInicio(),
                domain.getPausaIniciadaEm(),
                domain.getTempoPausadoSegundos(),
                domain.calcularTempoBrutoSegundos(referenciaAgora),
                domain.calcularTempoPausadoTotalSegundos(referenciaAgora),
                domain.calcularTempoLiquidoReparoSegundos(referenciaAgora),
                domain.getDataFim(),
                domain.getAtualizadoEm());
    }

    private OrdemServicoDetalheView mapDetalheSemListas(ResultSet rs, Instant referenciaAgora) throws SQLException {
        OrdemServico domain = buildDomainForMetrics(rs);
        return new OrdemServicoDetalheView(
                domain.getId(),
                domain.getIdChamado(),
                rs.getString("protocolo_chamado"),
                rs.getString("categoria_problema"),
                rs.getString("prioridade_chamado"),
                rs.getString("status_chamado"),
                rs.getString("descricao_chamado"),
                rs.getLong("id_laboratorio"),
                rs.getString("laboratorio_nome"),
                rs.getString("laboratorio_bloco"),
                rs.getString("laboratorio_sala"),
                rs.getObject("id_equipamento", Long.class),
                rs.getString("equipamento_patrimonio"),
                rs.getString("equipamento_tag_interna"),
                rs.getString("equipamento_categoria"),
                rs.getString("equipamento_modelo"),
                rs.getString("equipamento_status_operacional"),
                rs.getString("solicitante_nome"),
                rs.getString("docente_presente_nome"),
                domain.getIdTecnico(),
                rs.getString("tecnico_nome"),
                domain.getDiagnosticoTecnico(),
                domain.getStatusReparo(),
                domain.getDataInicio(),
                domain.getPausaIniciadaEm(),
                domain.getTempoPausadoSegundos(),
                domain.calcularTempoBrutoSegundos(referenciaAgora),
                domain.calcularTempoPausadoTotalSegundos(referenciaAgora),
                domain.calcularTempoLiquidoReparoSegundos(referenciaAgora),
                domain.getDataFim(),
                domain.getAtualizadoEm(),
                List.of(),
                List.of());
    }

    private OrdemServico buildDomainForMetrics(ResultSet rs) throws SQLException {
        return OrdemServico.reconstituir(
                rs.getLong("id_os"),
                rs.getLong("id_chamado"),
                rs.getLong("id_tecnico"),
                rs.getString("diagnostico_tecnico"),
                StatusReparo.valueOf(rs.getString("status_reparo")),
                toInstant(rs, "data_inicio"),
                toInstant(rs, "pausa_iniciada_em"),
                rs.getLong("tempo_pausado_segundos"),
                toInstant(rs, "data_fim"),
                toInstant(rs, "atualizado_em"));
    }

    private Instant toInstant(ResultSet rs, String col) throws SQLException {
        OffsetDateTime value = rs.getObject(col, OffsetDateTime.class);
        return value != null ? value.toInstant() : null;
    }
}
