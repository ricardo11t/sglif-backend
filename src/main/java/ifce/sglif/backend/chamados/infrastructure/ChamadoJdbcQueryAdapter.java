package ifce.sglif.backend.chamados.infrastructure;

import ifce.sglif.backend.chamados.domain.CategoriaProblema;
import ifce.sglif.backend.chamados.domain.ChamadoDetalheView;
import ifce.sglif.backend.chamados.domain.ChamadoInteracaoRepository;
import ifce.sglif.backend.chamados.domain.ChamadoInteracaoView;
import ifce.sglif.backend.chamados.domain.ChamadoQueryPort;
import ifce.sglif.backend.chamados.domain.ChamadoResumoView;
import ifce.sglif.backend.chamados.domain.EquipamentoOpcaoChamadoView;
import ifce.sglif.backend.chamados.domain.PrioridadeChamado;
import ifce.sglif.backend.chamados.domain.StatusChamado;
import ifce.sglif.backend.chamados.domain.TipoChamado;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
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
public class ChamadoJdbcQueryAdapter implements ChamadoQueryPort {

    private static final String BASE_SELECT = """
            SELECT c.id_chamado,
                   c.protocolo,
                   c.tipo_chamado,
                   c.categoria_problema,
                   c.prioridade,
                   c.status_chamado,
                   c.id_lab_origem,
                   lo.nome_identificacao AS lab_origem_nome,
                   lo.bloco AS lab_origem_bloco,
                   lo.sala AS lab_origem_sala,
                   c.id_lab_destino,
                   ld.nome_identificacao AS lab_destino_nome,
                   c.id_equipamento,
                   e.numero_patrimonio AS equipamento_patrimonio,
                   e.tag_interna AS equipamento_tag_interna,
                   e.categoria AS equipamento_categoria,
                   e.fabricante_modelo AS equipamento_modelo,
                   c.id_solicitante,
                   us.nome_completo AS solicitante_nome,
                   us.perfil_acesso AS solicitante_perfil,
                   c.id_docente_presente,
                   ud.nome_completo AS docente_presente_nome,
                   c.id_tecnico_atribuido,
                   ut.nome_completo AS tecnico_atribuido_nome,
                   c.descricao_justificativa,
                   c.motivo_cancelamento,
                   os.id_os AS id_ordem_servico,
                   os.status_reparo AS status_ordem_servico,
                   c.data_abertura,
                   c.data_triagem,
                   c.data_fechamento,
                   c.atualizado_em
            FROM chamado c
            JOIN laboratorio lo ON lo.id_laboratorio = c.id_lab_origem
            LEFT JOIN laboratorio ld ON ld.id_laboratorio = c.id_lab_destino
            LEFT JOIN equipamento_ativo e ON e.id_equipamento = c.id_equipamento
            JOIN usuario us ON us.id_usuario = c.id_solicitante
            LEFT JOIN usuario ud ON ud.id_usuario = c.id_docente_presente
            LEFT JOIN usuario ut ON ut.id_usuario = c.id_tecnico_atribuido
            LEFT JOIN ordem_servico os ON os.id_chamado = c.id_chamado
            """;

    private final JdbcClient jdbcClient;
    private final ChamadoInteracaoRepository interacaoRepository;

    public ChamadoJdbcQueryAdapter(
            JdbcClient jdbcClient,
            ChamadoInteracaoRepository interacaoRepository) {
        this.jdbcClient = jdbcClient;
        this.interacaoRepository = interacaoRepository;
    }

    @Override
    public PageResult<ChamadoResumoView> listarPaginado(
            StatusChamado statusChamado,
            TipoChamado tipoChamado,
            PrioridadeChamado prioridade,
            CategoriaProblema categoriaProblema,
            Long idLaboratorio,
            String busca,
            Long somenteSolicitanteId,
            Long participanteDocenteOuSolicitanteId,
            int page,
            int size) {
        StringBuilder where = new StringBuilder(" WHERE 1=1 ");
        Map<String, Object> params = new LinkedHashMap<>();

        if (statusChamado != null) {
            where.append(" AND c.status_chamado = :statusChamado ");
            params.put("statusChamado", statusChamado.name());
        }
        if (tipoChamado != null) {
            where.append(" AND c.tipo_chamado = :tipoChamado ");
            params.put("tipoChamado", tipoChamado.name());
        }
        if (prioridade != null) {
            where.append(" AND c.prioridade = :prioridade ");
            params.put("prioridade", prioridade.name());
        }
        if (categoriaProblema != null) {
            where.append(" AND c.categoria_problema = :categoriaProblema ");
            params.put("categoriaProblema", categoriaProblema.name());
        }
        if (idLaboratorio != null) {
            where.append(" AND c.id_lab_origem = :idLaboratorio ");
            params.put("idLaboratorio", idLaboratorio);
        }
        if (somenteSolicitanteId != null) {
            where.append(" AND c.id_solicitante = :somenteSolicitanteId ");
            params.put("somenteSolicitanteId", somenteSolicitanteId);
        }
        if (participanteDocenteOuSolicitanteId != null) {
            where.append("""
                     AND (c.id_solicitante = :participanteId
                          OR c.id_docente_presente = :participanteId)
                    """);
            params.put("participanteId", participanteDocenteOuSolicitanteId);
        }
        if (busca != null && !busca.isBlank()) {
            where.append("""
                     AND (LOWER(c.protocolo) LIKE :busca
                          OR LOWER(c.descricao_justificativa) LIKE :busca
                          OR LOWER(lo.nome_identificacao) LIKE :busca
                          OR LOWER(us.nome_completo) LIKE :busca
                          OR LOWER(COALESCE(e.numero_patrimonio, '')) LIKE :busca
                          OR LOWER(COALESCE(e.tag_interna, '')) LIKE :busca)
                    """);
            params.put("busca", "%" + busca.trim().toLowerCase(Locale.ROOT) + "%");
        }

        String countSql = """
                SELECT COUNT(*)
                FROM chamado c
                JOIN laboratorio lo ON lo.id_laboratorio = c.id_lab_origem
                LEFT JOIN equipamento_ativo e ON e.id_equipamento = c.id_equipamento
                JOIN usuario us ON us.id_usuario = c.id_solicitante
                """ + where;

        long totalElements = jdbcClient.sql(countSql)
                .params(params)
                .query(Long.class)
                .single();

        Map<String, Object> pageParams = new LinkedHashMap<>(params);
        pageParams.put("limit", size);
        pageParams.put("offset", page * size);

        String listSql = BASE_SELECT + where + """
                ORDER BY CASE c.status_chamado
                             WHEN 'ABERTO' THEN 0
                             WHEN 'EM_ATENDIMENTO' THEN 1
                             WHEN 'AGUARDANDO_INFORMACAO' THEN 2
                             WHEN 'CONCLUIDO' THEN 3
                             ELSE 4
                         END,
                         CASE c.prioridade
                             WHEN 'CRITICA' THEN 0
                             WHEN 'ALTA' THEN 1
                             WHEN 'MEDIA' THEN 2
                             ELSE 3
                         END,
                         c.data_abertura DESC,
                         c.id_chamado DESC
                LIMIT :limit OFFSET :offset
                """;

        List<ChamadoResumoView> content = jdbcClient.sql(listSql)
                .params(pageParams)
                .query((rs, rowNum) -> mapResumo(rs))
                .list();

        int totalPages = totalElements == 0 ? 0 : (int) Math.ceil((double) totalElements / size);
        return new PageResult<>(content, page, size, totalElements, totalPages);
    }

    @Override
    public Optional<ChamadoDetalheView> buscarDetalhePorId(Long idChamado, boolean incluirComentariosInternos) {
        if (idChamado == null) {
            return Optional.empty();
        }
        Optional<ChamadoDetalheView> baseOpt = jdbcClient.sql(BASE_SELECT + " WHERE c.id_chamado = :idChamado ")
                .param("idChamado", idChamado)
                .query((rs, rowNum) -> mapDetalheSemInteracoes(rs))
                .optional();
        if (baseOpt.isEmpty()) {
            return Optional.empty();
        }
        List<ChamadoInteracaoView> interacoes = interacaoRepository.listarPorChamado(
                idChamado,
                incluirComentariosInternos);
        ChamadoDetalheView base = baseOpt.get();
        return Optional.of(new ChamadoDetalheView(
                base.id(),
                base.protocolo(),
                base.tipoChamado(),
                base.categoriaProblema(),
                base.prioridade(),
                base.statusChamado(),
                base.idLabOrigem(),
                base.labOrigemNome(),
                base.labOrigemBloco(),
                base.labOrigemSala(),
                base.idLabDestino(),
                base.labDestinoNome(),
                base.idEquipamento(),
                base.equipamentoPatrimonio(),
                base.equipamentoTagInterna(),
                base.equipamentoCategoria(),
                base.equipamentoModelo(),
                base.idSolicitante(),
                base.solicitanteNome(),
                base.solicitantePerfil(),
                base.idDocentePresente(),
                base.docentePresenteNome(),
                base.idTecnicoAtribuido(),
                base.tecnicoAtribuidoNome(),
                base.descricaoJustificativa(),
                base.motivoCancelamento(),
                base.idOrdemServico(),
                base.statusOrdemServico(),
                base.dataAbertura(),
                base.dataTriagem(),
                base.dataFechamento(),
                base.atualizadoEm(),
                interacoes));
    }

    @Override
    public List<EquipamentoOpcaoChamadoView> listarEquipamentosOpcoesPorLaboratorio(Long idLaboratorio) {
        if (idLaboratorio == null) {
            return List.of();
        }
        String sql = """
                SELECT e.id_equipamento,
                       e.numero_patrimonio,
                       e.tag_interna,
                       e.categoria,
                       e.fabricante_modelo,
                       e.status_operacional,
                       ativo.protocolo AS protocolo_ativo
                FROM equipamento_ativo e
                LEFT JOIN LATERAL (
                    SELECT c.protocolo
                    FROM chamado c
                    WHERE c.id_equipamento = e.id_equipamento
                      AND c.tipo_chamado IN ('MANUTENCAO', 'MOVIMENTACAO')
                      AND c.status_chamado IN ('ABERTO', 'EM_ATENDIMENTO', 'AGUARDANDO_INFORMACAO')
                    ORDER BY CASE WHEN c.tipo_chamado = 'MANUTENCAO' THEN 0 ELSE 1 END,
                             c.data_abertura DESC
                    LIMIT 1
                ) ativo ON TRUE
                WHERE e.id_laboratorio = :idLaboratorio
                  AND e.status_operacional <> 'INATIVO'
                ORDER BY e.categoria ASC, COALESCE(e.numero_patrimonio, e.tag_interna) ASC
                """;
        return jdbcClient.sql(sql)
                .param("idLaboratorio", idLaboratorio)
                .query((rs, rowNum) -> {
                    StatusOperacionalEquipamento status = StatusOperacionalEquipamento
                            .valueOf(rs.getString("status_operacional"));
                    String protocoloAtivo = rs.getString("protocolo_ativo");
                    boolean disponivel = status != StatusOperacionalEquipamento.EM_MANUTENCAO
                            && status != StatusOperacionalEquipamento.EM_TRANSFERENCIA
                            && protocoloAtivo == null;
                    return new EquipamentoOpcaoChamadoView(
                            rs.getLong("id_equipamento"),
                            rs.getString("numero_patrimonio"),
                            rs.getString("tag_interna"),
                            rs.getString("categoria"),
                            rs.getString("fabricante_modelo"),
                            status,
                            disponivel,
                            protocoloAtivo);
                })
                .list();
    }

    private ChamadoResumoView mapResumo(ResultSet rs) throws SQLException {
        return new ChamadoResumoView(
                rs.getLong("id_chamado"),
                rs.getString("protocolo"),
                TipoChamado.valueOf(rs.getString("tipo_chamado")),
                CategoriaProblema.valueOf(rs.getString("categoria_problema")),
                PrioridadeChamado.valueOf(rs.getString("prioridade")),
                StatusChamado.valueOf(rs.getString("status_chamado")),
                rs.getLong("id_lab_origem"),
                rs.getString("lab_origem_nome"),
                rs.getString("lab_origem_bloco"),
                rs.getString("lab_origem_sala"),
                rs.getObject("id_equipamento", Long.class),
                rs.getString("equipamento_patrimonio"),
                rs.getString("equipamento_tag_interna"),
                rs.getString("equipamento_categoria"),
                rs.getLong("id_solicitante"),
                rs.getString("solicitante_nome"),
                rs.getString("solicitante_perfil"),
                rs.getObject("id_docente_presente", Long.class),
                rs.getString("docente_presente_nome"),
                rs.getObject("id_tecnico_atribuido", Long.class),
                rs.getString("tecnico_atribuido_nome"),
                rs.getObject("id_ordem_servico", Long.class),
                rs.getString("status_ordem_servico"),
                toInstant(rs, "data_abertura"),
                toInstant(rs, "data_triagem"),
                toInstant(rs, "data_fechamento"),
                toInstant(rs, "atualizado_em"));
    }

    private ChamadoDetalheView mapDetalheSemInteracoes(ResultSet rs) throws SQLException {
        return new ChamadoDetalheView(
                rs.getLong("id_chamado"),
                rs.getString("protocolo"),
                TipoChamado.valueOf(rs.getString("tipo_chamado")),
                CategoriaProblema.valueOf(rs.getString("categoria_problema")),
                PrioridadeChamado.valueOf(rs.getString("prioridade")),
                StatusChamado.valueOf(rs.getString("status_chamado")),
                rs.getLong("id_lab_origem"),
                rs.getString("lab_origem_nome"),
                rs.getString("lab_origem_bloco"),
                rs.getString("lab_origem_sala"),
                rs.getObject("id_lab_destino", Long.class),
                rs.getString("lab_destino_nome"),
                rs.getObject("id_equipamento", Long.class),
                rs.getString("equipamento_patrimonio"),
                rs.getString("equipamento_tag_interna"),
                rs.getString("equipamento_categoria"),
                rs.getString("equipamento_modelo"),
                rs.getLong("id_solicitante"),
                rs.getString("solicitante_nome"),
                rs.getString("solicitante_perfil"),
                rs.getObject("id_docente_presente", Long.class),
                rs.getString("docente_presente_nome"),
                rs.getObject("id_tecnico_atribuido", Long.class),
                rs.getString("tecnico_atribuido_nome"),
                rs.getString("descricao_justificativa"),
                rs.getString("motivo_cancelamento"),
                rs.getObject("id_ordem_servico", Long.class),
                rs.getString("status_ordem_servico"),
                toInstant(rs, "data_abertura"),
                toInstant(rs, "data_triagem"),
                toInstant(rs, "data_fechamento"),
                toInstant(rs, "atualizado_em"),
                List.of());
    }

    private Instant toInstant(ResultSet rs, String col) throws SQLException {
        OffsetDateTime value = rs.getObject(col, OffsetDateTime.class);
        return value != null ? value.toInstant() : null;
    }
}
