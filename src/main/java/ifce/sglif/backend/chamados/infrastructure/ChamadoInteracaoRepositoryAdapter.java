package ifce.sglif.backend.chamados.infrastructure;

import ifce.sglif.backend.chamados.domain.ChamadoInteracao;
import ifce.sglif.backend.chamados.domain.ChamadoInteracaoRepository;
import ifce.sglif.backend.chamados.domain.ChamadoInteracaoView;
import ifce.sglif.backend.chamados.domain.TipoInteracaoChamado;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
public class ChamadoInteracaoRepositoryAdapter implements ChamadoInteracaoRepository {

    private final ChamadoInteracaoJpaRepository jpaRepository;
    private final JdbcClient jdbcClient;

    public ChamadoInteracaoRepositoryAdapter(
            ChamadoInteracaoJpaRepository jpaRepository,
            JdbcClient jdbcClient) {
        this.jpaRepository = jpaRepository;
        this.jdbcClient = jdbcClient;
    }

    @Override
    public ChamadoInteracao salvar(ChamadoInteracao interacao) {
        ChamadoInteracaoJpaEntity entity = new ChamadoInteracaoJpaEntity();
        entity.setId(interacao.getId());
        entity.setIdChamado(interacao.getIdChamado());
        entity.setIdAutor(interacao.getIdAutor());
        entity.setTipoInteracao(interacao.getTipoInteracao());
        entity.setMensagem(interacao.getMensagem());
        entity.setDataHora(interacao.getDataHora());
        ChamadoInteracaoJpaEntity saved = jpaRepository.saveAndFlush(entity);
        return ChamadoInteracao.reconstituir(
                saved.getId(),
                saved.getIdChamado(),
                saved.getIdAutor(),
                saved.getTipoInteracao(),
                saved.getMensagem(),
                saved.getDataHora());
    }

    @Override
    public List<ChamadoInteracaoView> listarPorChamado(Long idChamado, boolean incluirComentariosInternos) {
        if (idChamado == null) {
            return List.of();
        }
        String sql = """
                SELECT ci.id_interacao,
                       ci.id_chamado,
                       ci.id_autor,
                       u.nome_completo AS autor_nome,
                       u.perfil_acesso AS autor_perfil,
                       ci.tipo_interacao,
                       ci.mensagem,
                       ci.data_hora
                FROM chamado_interacao ci
                JOIN usuario u ON u.id_usuario = ci.id_autor
                WHERE ci.id_chamado = :idChamado
                """ + (incluirComentariosInternos ? "" : " AND ci.tipo_interacao <> 'COMENTARIO_INTERNO' ") + """
                ORDER BY ci.data_hora ASC, ci.id_interacao ASC
                """;
        return jdbcClient.sql(sql)
                .param("idChamado", idChamado)
                .query((rs, rowNum) -> mapView(rs))
                .list();
    }

    private ChamadoInteracaoView mapView(ResultSet rs) throws SQLException {
        OffsetDateTime dataHora = rs.getObject("data_hora", OffsetDateTime.class);
        return new ChamadoInteracaoView(
                rs.getLong("id_interacao"),
                rs.getLong("id_chamado"),
                rs.getLong("id_autor"),
                rs.getString("autor_nome"),
                rs.getString("autor_perfil"),
                TipoInteracaoChamado.valueOf(rs.getString("tipo_interacao")),
                rs.getString("mensagem"),
                dataHora != null ? dataHora.toInstant() : null);
    }
}
