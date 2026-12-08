package ifce.sglif.backend.portalpublico.infrastructure;

import ifce.sglif.backend.portalpublico.domain.DisponibilidadeLaboratorioCalculator;
import ifce.sglif.backend.portalpublico.domain.EquipamentoCategoriaResumoView;
import ifce.sglif.backend.portalpublico.domain.EstadoOperacionalLaboratorio;
import ifce.sglif.backend.portalpublico.domain.LaboratorioPublicoDetalheView;
import ifce.sglif.backend.portalpublico.domain.LaboratorioPublicoResumoView;
import ifce.sglif.backend.portalpublico.domain.PortalPublicoFiltrosView;
import ifce.sglif.backend.portalpublico.domain.PortalPublicoQueryPort;
import ifce.sglif.backend.shared.domain.PageResult;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class PortalPublicoJdbcQueryAdapter implements PortalPublicoQueryPort {

    private static final String CTE_BASE = """
            WITH equip_agg AS (
                SELECT id_laboratorio,
                       COUNT(*) FILTER (WHERE status_operacional <> 'INATIVO') AS eq_totais,
                       COUNT(*) FILTER (WHERE status_operacional = 'OPERACIONAL') AS eq_operacionais,
                       COUNT(*) FILTER (WHERE status_operacional = 'COM_DEFEITO') AS eq_defeito,
                       COUNT(*) FILTER (WHERE status_operacional = 'EM_MANUTENCAO') AS eq_manutencao
                FROM equipamento_ativo
                GROUP BY id_laboratorio
            ),
            cham_agg AS (
                SELECT id_lab_origem AS id_laboratorio,
                       COUNT(*) AS chamados_abertos
                FROM chamado
                WHERE tipo_chamado = 'MANUTENCAO'
                  AND status_chamado IN ('ABERTO', 'EM_ATENDIMENTO', 'AGUARDANDO_INFORMACAO')
                GROUP BY id_lab_origem
            ),
            lab_status AS (
                SELECT l.id_laboratorio,
                       l.nome_identificacao,
                       l.bloco,
                       l.sala,
                       l.curso,
                       l.capacidade_alunos,
                       l.status_laboratorio,
                       l.previsao_retorno,
                       COALESCE(ea.eq_totais, 0) AS eq_totais,
                       COALESCE(ea.eq_operacionais, 0) AS eq_operacionais,
                       COALESCE(ea.eq_defeito, 0) AS eq_defeito,
                       COALESCE(ea.eq_manutencao, 0) AS eq_manutencao,
                       COALESCE(ca.chamados_abertos, 0) AS chamados_abertos,
                       CASE
                           WHEN l.status_laboratorio = 'INATIVO' THEN 'INTERDITADO'
                           WHEN COALESCE(ea.eq_defeito, 0) > 0
                             OR COALESCE(ea.eq_manutencao, 0) > 0
                             OR COALESCE(ca.chamados_abertos, 0) > 0 THEN 'MANUTENCAO_PARCIAL'
                           ELSE 'OPERACIONAL'
                       END AS estado_operacional
                FROM laboratorio l
                LEFT JOIN equip_agg ea ON ea.id_laboratorio = l.id_laboratorio
                LEFT JOIN cham_agg ca ON ca.id_laboratorio = l.id_laboratorio
            )
            """;

    private final JdbcClient jdbcClient;

    public PortalPublicoJdbcQueryAdapter(JdbcClient jdbcClient) {
        this.jdbcClient = jdbcClient;
    }

    @Override
    public PageResult<LaboratorioPublicoResumoView> listarPublico(
            String bloco,
            String curso,
            EstadoOperacionalLaboratorio estadoOperacional,
            String busca,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (bloco != null && !bloco.isBlank()) {
            where.append(" AND LOWER(TRIM(ls.bloco)) = LOWER(TRIM(:bloco)) ");
            params.put("bloco", bloco);
        }
        if (curso != null && !curso.isBlank()) {
            where.append(" AND LOWER(TRIM(ls.curso)) = LOWER(TRIM(:curso)) ");
            params.put("curso", curso);
        }
        if (estadoOperacional != null) {
            where.append(" AND ls.estado_operacional = :estadoOperacional ");
            params.put("estadoOperacional", estadoOperacional.name());
        }
        if (busca != null && !busca.isBlank()) {
            where.append("""
                     AND (LOWER(ls.nome_identificacao) LIKE :busca
                       OR LOWER(ls.bloco) LIKE :busca
                       OR LOWER(ls.sala) LIKE :busca
                       OR LOWER(COALESCE(ls.curso, '')) LIKE :busca)
                    """);
            params.put("busca", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }

        long totalElements = jdbcClient.sql(CTE_BASE + " SELECT COUNT(*) FROM lab_status ls " + where)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String listSql = CTE_BASE + " SELECT * FROM lab_status ls " + where + """
                ORDER BY ls.bloco ASC, ls.sala ASC, ls.nome_identificacao ASC
                LIMIT :limit OFFSET :offset
                """;

        List<LaboratorioPublicoResumoView> content = jdbcClient.sql(listSql)
                .params(pageParams)
                .query((rs, rowNum) -> mapResumo(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    @Override
    public Optional<LaboratorioPublicoDetalheView> buscarPublicoPorId(Long idLaboratorio) {
        if (idLaboratorio == null) {
            return Optional.empty();
        }
        Optional<LaboratorioPublicoResumoView> baseOpt = jdbcClient
                .sql(CTE_BASE + " SELECT * FROM lab_status ls WHERE ls.id_laboratorio = :idLaboratorio ")
                .param("idLaboratorio", idLaboratorio)
                .query((rs, rowNum) -> mapResumo(rs))
                .optional();
        if (baseOpt.isEmpty()) {
            return Optional.empty();
        }

        List<EquipamentoCategoriaResumoView> categorias = jdbcClient.sql("""
                SELECT e.categoria,
                       COUNT(*) AS total,
                       COUNT(*) FILTER (WHERE e.status_operacional = 'OPERACIONAL') AS operacionais,
                       COUNT(*) FILTER (WHERE e.status_operacional = 'COM_DEFEITO') AS defeito,
                       COUNT(*) FILTER (WHERE e.status_operacional = 'EM_MANUTENCAO') AS manutencao
                FROM equipamento_ativo e
                WHERE e.id_laboratorio = :idLaboratorio
                  AND e.status_operacional <> 'INATIVO'
                GROUP BY e.categoria
                ORDER BY e.categoria ASC
                """)
                .param("idLaboratorio", idLaboratorio)
                .query((rs, rowNum) -> new EquipamentoCategoriaResumoView(
                        rs.getString("categoria"),
                        rs.getInt("total"),
                        rs.getInt("operacionais"),
                        rs.getInt("defeito"),
                        rs.getInt("manutencao")))
                .list();

        LaboratorioPublicoResumoView r = baseOpt.get();
        return Optional.of(new LaboratorioPublicoDetalheView(
                r.id(),
                r.nomeIdentificacao(),
                r.bloco(),
                r.sala(),
                r.curso(),
                r.capacidadeAlunos(),
                r.statusCadastro(),
                r.estadoOperacional(),
                r.previsaoRetorno(),
                r.mensagemIndisponibilidade(),
                r.equipamentosTotais(),
                r.equipamentosOperacionais(),
                r.equipamentosComDefeito(),
                r.equipamentosEmManutencao(),
                r.chamadosManutencaoAbertos(),
                categorias));
    }

    @Override
    public PortalPublicoFiltrosView listarFiltrosDisponiveis() {
        List<String> blocos = jdbcClient.sql("""
                SELECT DISTINCT TRIM(bloco) AS valor
                FROM laboratorio
                WHERE NULLIF(TRIM(bloco), '') IS NOT NULL
                ORDER BY 1 ASC
                """)
                .query(String.class)
                .list();
        List<String> cursos = jdbcClient.sql("""
                SELECT DISTINCT TRIM(curso) AS valor
                FROM laboratorio
                WHERE NULLIF(TRIM(curso), '') IS NOT NULL
                ORDER BY 1 ASC
                """)
                .query(String.class)
                .list();
        return new PortalPublicoFiltrosView(blocos, cursos);
    }

    private LaboratorioPublicoResumoView mapResumo(ResultSet rs) throws SQLException {
        String statusCadastro = rs.getString("status_laboratorio");
        LocalDate previsaoRetorno = rs.getObject("previsao_retorno", LocalDate.class);
        int eqTotais = rs.getInt("eq_totais");
        int eqOperacionais = rs.getInt("eq_operacionais");
        int eqDefeito = rs.getInt("eq_defeito");
        int eqManutencao = rs.getInt("eq_manutencao");
        int chamadosAbertos = rs.getInt("chamados_abertos");

        EstadoOperacionalLaboratorio estado = DisponibilidadeLaboratorioCalculator.calcularEstado(
                statusCadastro, eqDefeito, eqManutencao, chamadosAbertos);
        String msg = DisponibilidadeLaboratorioCalculator.formatarMensagemIndisponibilidade(
                estado, previsaoRetorno);

        return new LaboratorioPublicoResumoView(
                rs.getLong("id_laboratorio"),
                rs.getString("nome_identificacao"),
                rs.getString("bloco"),
                rs.getString("sala"),
                rs.getString("curso"),
                rs.getObject("capacidade_alunos", Integer.class),
                statusCadastro,
                estado,
                previsaoRetorno,
                msg,
                eqTotais,
                eqOperacionais,
                eqDefeito,
                eqManutencao,
                chamadosAbertos);
    }
}
