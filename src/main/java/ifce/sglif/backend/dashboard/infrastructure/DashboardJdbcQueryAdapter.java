package ifce.sglif.backend.dashboard.infrastructure;

import ifce.sglif.backend.dashboard.domain.BlocoDesempenhoView;
import ifce.sglif.backend.dashboard.domain.DashboardFiltro;
import ifce.sglif.backend.dashboard.domain.DashboardFiltrosView;
import ifce.sglif.backend.dashboard.domain.DashboardMetricasView;
import ifce.sglif.backend.dashboard.domain.DashboardQueryPort;
import ifce.sglif.backend.dashboard.domain.ItemContagemView;
import ifce.sglif.backend.dashboard.domain.SerieTemporalChamadosView;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class DashboardJdbcQueryAdapter implements DashboardQueryPort {

    private static final String BASE_JOINS = """
            FROM chamado c
            JOIN laboratorio l ON l.id_laboratorio = c.id_lab_origem
            LEFT JOIN equipamento_ativo e ON e.id_equipamento = c.id_equipamento
            """;

    private final JdbcClient jdbcClient;

    public DashboardJdbcQueryAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public DashboardMetricasView calcularMetricas(DashboardFiltro filtro) {
        Map<String, Object> params = new LinkedHashMap<>();
        String where = buildWhere(filtro, params);

        SummaryRow summary = jdbcClient.sql("""
                SELECT COUNT(*) AS total,
                       COUNT(*) FILTER (WHERE c.status_chamado = 'ABERTO') AS abertos,
                       COUNT(*) FILTER (WHERE c.status_chamado = 'EM_ATENDIMENTO') AS em_atendimento,
                       COUNT(*) FILTER (WHERE c.status_chamado = 'AGUARDANDO_INFORMACAO') AS aguardando_info,
                       COUNT(*) FILTER (WHERE c.status_chamado = 'CONCLUIDO') AS concluidos,
                       COUNT(*) FILTER (WHERE c.status_chamado = 'CANCELADO') AS cancelados,
                       COUNT(*) FILTER (WHERE c.status_chamado = 'CONCLUIDO' AND c.data_fechamento IS NOT NULL) AS concluidos_validos,
                       COALESCE(AVG(GREATEST(0, EXTRACT(EPOCH FROM (c.data_fechamento - c.data_abertura))))
                           FILTER (WHERE c.status_chamado = 'CONCLUIDO' AND c.data_fechamento IS NOT NULL), 0) AS tma_segundos,
                       COALESCE(AVG(GREATEST(0, EXTRACT(EPOCH FROM (c.data_triagem - c.data_abertura))))
                           FILTER (WHERE c.data_triagem IS NOT NULL), 0) AS triagem_segundos
                """ + BASE_JOINS + where)
                .params(params)
                .query((rs, rowNum) -> new SummaryRow(
                        rs.getLong("total"),
                        rs.getLong("abertos"),
                        rs.getLong("em_atendimento"),
                        rs.getLong("aguardando_info"),
                        rs.getLong("concluidos"),
                        rs.getLong("cancelados"),
                        rs.getLong("concluidos_validos"),
                        rs.getDouble("tma_segundos"),
                        rs.getDouble("triagem_segundos")))
                .single();

        if (summary.total() == 0) {
            return DashboardMetricasView.vazio();
        }

        MttrRow mttr = jdbcClient.sql("""
                SELECT COUNT(*) AS os_finalizadas,
                       COALESCE(AVG(GREATEST(0, EXTRACT(EPOCH FROM (os.data_fim - os.data_inicio)) - os.tempo_pausado_segundos)), 0) AS mttr_segundos,
                       COALESCE(AVG(os.tempo_pausado_segundos), 0) AS pausa_media_segundos
                FROM ordem_servico os
                JOIN chamado c ON c.id_chamado = os.id_chamado
                JOIN laboratorio l ON l.id_laboratorio = c.id_lab_origem
                LEFT JOIN equipamento_ativo e ON e.id_equipamento = c.id_equipamento
                """ + where + " AND os.status_reparo = 'FINALIZADO' AND os.data_fim IS NOT NULL ")
                .params(params)
                .query((rs, rowNum) -> new MttrRow(
                        rs.getLong("os_finalizadas"),
                        rs.getDouble("mttr_segundos"),
                        rs.getDouble("pausa_media_segundos")))
                .single();

        List<ItemContagemView> porStatus = List.of(
                new ItemContagemView("ABERTO", summary.abertos()),
                new ItemContagemView("EM_ATENDIMENTO", summary.emAtendimento()),
                new ItemContagemView("AGUARDANDO_INFORMACAO", summary.aguardandoInfo()),
                new ItemContagemView("CONCLUIDO", summary.concluidos()),
                new ItemContagemView("CANCELADO", summary.cancelados()));

        List<ItemContagemView> porPrioridade = jdbcClient.sql("""
                SELECT c.prioridade AS chave, COUNT(*) AS quantidade
                """ + BASE_JOINS + where + """
                GROUP BY c.prioridade
                ORDER BY CASE c.prioridade
                             WHEN 'CRITICA' THEN 0
                             WHEN 'ALTA' THEN 1
                             WHEN 'MEDIA' THEN 2
                             ELSE 3
                         END
                """)
                .params(params)
                .query((rs, rowNum) -> new ItemContagemView(
                        rs.getString("chave"),
                        rs.getLong("quantidade")))
                .list();

        List<ItemContagemView> porCategoria = jdbcClient.sql("""
                SELECT c.categoria_problema AS chave, COUNT(*) AS quantidade
                """ + BASE_JOINS + where + """
                GROUP BY c.categoria_problema
                ORDER BY COUNT(*) DESC, c.categoria_problema ASC
                """)
                .params(params)
                .query((rs, rowNum) -> new ItemContagemView(
                        rs.getString("chave"),
                        rs.getLong("quantidade")))
                .list();

        List<BlocoDesempenhoView> porBloco = jdbcClient.sql("""
                SELECT TRIM(l.bloco) AS bloco,
                       COUNT(*) AS total_chamados,
                       COUNT(*) FILTER (WHERE c.status_chamado IN ('ABERTO', 'EM_ATENDIMENTO', 'AGUARDANDO_INFORMACAO')) AS abertos,
                       COUNT(*) FILTER (WHERE c.status_chamado = 'CONCLUIDO') AS concluidos,
                       COALESCE(AVG(GREATEST(0, EXTRACT(EPOCH FROM (c.data_fechamento - c.data_abertura))))
                           FILTER (WHERE c.status_chamado = 'CONCLUIDO' AND c.data_fechamento IS NOT NULL), 0) AS tma_segundos,
                       COALESCE(AVG(GREATEST(0, EXTRACT(EPOCH FROM (os.data_fim - os.data_inicio)) - os.tempo_pausado_segundos))
                           FILTER (WHERE os.status_reparo = 'FINALIZADO' AND os.data_fim IS NOT NULL), 0) AS mttr_segundos
                FROM chamado c
                JOIN laboratorio l ON l.id_laboratorio = c.id_lab_origem
                LEFT JOIN equipamento_ativo e ON e.id_equipamento = c.id_equipamento
                LEFT JOIN ordem_servico os ON os.id_chamado = c.id_chamado
                """ + where + """
                GROUP BY TRIM(l.bloco)
                ORDER BY COUNT(*) DESC, TRIM(l.bloco) ASC
                """)
                .params(params)
                .query((rs, rowNum) -> new BlocoDesempenhoView(
                        rs.getString("bloco"),
                        rs.getLong("total_chamados"),
                        rs.getLong("abertos"),
                        rs.getLong("concluidos"),
                        secondsToHours(rs.getDouble("tma_segundos")),
                        secondsToHours(rs.getDouble("mttr_segundos"))))
                .list();

        List<SerieTemporalChamadosView> serieTemporal = jdbcClient.sql("""
                SELECT (c.data_abertura AT TIME ZONE 'UTC')::date AS data_ref,
                       COUNT(*) AS abertos,
                       COUNT(*) FILTER (WHERE c.status_chamado = 'CONCLUIDO') AS concluidos
                """ + BASE_JOINS + where + """
                GROUP BY (c.data_abertura AT TIME ZONE 'UTC')::date
                ORDER BY data_ref ASC
                """)
                .params(params)
                .query((rs, rowNum) -> new SerieTemporalChamadosView(
                        rs.getObject("data_ref", LocalDate.class),
                        rs.getLong("abertos"),
                        rs.getLong("concluidos")))
                .list();

        return new DashboardMetricasView(
                false,
                null,
                summary.total(),
                summary.abertos(),
                summary.emAtendimento(),
                summary.aguardandoInfo(),
                summary.concluidos(),
                summary.cancelados(),
                secondsToHours(summary.tmaSegundos()),
                Math.round(summary.tmaSegundos()),
                secondsToMinutes(summary.triagemSegundos()),
                Math.round(summary.triagemSegundos()),
                secondsToHours(mttr.mttrSegundos()),
                Math.round(mttr.mttrSegundos()),
                secondsToHours(mttr.pausaMediaSegundos()),
                mttr.osFinalizadas(),
                summary.concluidosValidos(),
                porStatus,
                porPrioridade,
                porCategoria,
                porBloco,
                serieTemporal);
    }

    @Override
    public DashboardFiltrosView listarFiltrosDisponiveis() {
        List<String> blocos = jdbcClient.sql("""
                SELECT DISTINCT TRIM(bloco) AS valor
                FROM laboratorio
                WHERE NULLIF(TRIM(bloco), '') IS NOT NULL
                ORDER BY 1 ASC
                """)
                .query(String.class)
                .list();
        List<String> categorias = jdbcClient.sql("""
                SELECT DISTINCT TRIM(categoria) AS valor
                FROM equipamento_ativo
                WHERE NULLIF(TRIM(categoria), '') IS NOT NULL
                ORDER BY 1 ASC
                """)
                .query(String.class)
                .list();
        return new DashboardFiltrosView(blocos, categorias);
    }

    private String buildWhere(DashboardFiltro filtro, Map<String, Object> params) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        if (filtro.inicio() != null) {
            where.append(" AND c.data_abertura >= :inicio ");
            params.put("inicio", OffsetDateTime.ofInstant(filtro.inicio(), ZoneOffset.UTC));
        }
        if (filtro.fim() != null) {
            where.append(" AND c.data_abertura <= :fim ");
            params.put("fim", OffsetDateTime.ofInstant(filtro.fim(), ZoneOffset.UTC));
        }
        if (filtro.bloco() != null) {
            where.append(" AND LOWER(TRIM(l.bloco)) = LOWER(TRIM(:bloco)) ");
            params.put("bloco", filtro.bloco());
        }
        if (filtro.categoriaEquipamento() != null) {
            where.append(" AND LOWER(TRIM(COALESCE(e.categoria, ''))) = LOWER(TRIM(:categoriaEquipamento)) ");
            params.put("categoriaEquipamento", filtro.categoriaEquipamento());
        }
        if (filtro.tipoChamado() != null) {
            where.append(" AND c.tipo_chamado = :tipoChamado ");
            params.put("tipoChamado", filtro.tipoChamado());
        }
        return where.toString();
    }

    private double secondsToHours(double seconds) {
        return Math.round((seconds / 3600.0) * 100.0) / 100.0;
    }

    private double secondsToMinutes(double seconds) {
        return Math.round((seconds / 60.0) * 100.0) / 100.0;
    }

    private record SummaryRow(
            long total,
            long abertos,
            long emAtendimento,
            long aguardandoInfo,
            long concluidos,
            long cancelados,
            long concluidosValidos,
            double tmaSegundos,
            double triagemSegundos) {
    }

    private record MttrRow(
            long osFinalizadas,
            double mttrSegundos,
            double pausaMediaSegundos) {
    }
}
