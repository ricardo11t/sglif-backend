package ifce.sglif.backend.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
import ifce.sglif.backend.dashboard.domain.DashboardMetricasView;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.usuarios.domain.EmailInstitucional;
import ifce.sglif.backend.usuarios.domain.MatriculaSiape;
import ifce.sglif.backend.usuarios.domain.NomeCompleto;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import java.sql.PreparedStatement;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class DashboardMetricasIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private LaboratorioRepository laboratorioRepository;

    @Autowired
    private EquipamentoAtivoRepository equipamentoRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void deveCalcularMetricasExatasTmaMttrComPausasEstadoVazioUc10E1EAtenderRnf01P95() throws Exception {
        String suffix = shortId();
        Usuario admin = criarUsuario("AdmDash", PerfilAcesso.ADMINISTRADOR);
        Usuario tecnico = criarUsuario("TecDash", PerfilAcesso.TECNICO);
        String adminToken = login(admin.getEmailInstitucional().valor());

        String bloco = "BLK-DASH-" + suffix;
        Laboratorio lab = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Dash " + suffix, bloco, "401", "Sistemas", 30,
                StatusLaboratorio.ATIVO, null, Instant.now()));
        EquipamentoAtivo eq = equipamentoRepository.salvar(EquipamentoAtivo.criar(
                lab.getId(), "PAT-DSH-" + suffix, null, "Servidor", "Dell PowerEdge", Instant.now()));

        Instant base = Instant.now().minusSeconds(14_400); // 4h atrás

        // 1. Insere 2 chamados exatos nesse bloco:
        //    - Ch1 CONCLUIDO: aberto há 4h, triado após 30m (1800s), fechado após 2h (TMA = 7200s = 2.0h)
        //      OS1 FINALIZADO: duração bruta 4h (14400s), pausado 3600s -> MTTR líquido = 10800s (3.0h)
        //    - Ch2 ABERTO: prioridade ALTA
        Long ch1Id = jdbcTemplate.queryForObject("""
                INSERT INTO chamado (
                    protocolo, categoria_problema, id_solicitante, id_tecnico_atribuido,
                    id_lab_origem, id_equipamento, tipo_chamado, prioridade, status_chamado,
                    descricao_justificativa, data_abertura, data_triagem, data_fechamento, atualizado_em
                ) VALUES (?, 'HARDWARE', ?, ?, ?, ?, 'MANUTENCAO', 'CRITICA', 'CONCLUIDO',
                          'Falha fonte', ?, ?, ?, ?)
                RETURNING id_chamado
                """,
                Long.class,
                "CHM-DS1-" + suffix,
                admin.getId(),
                tecnico.getId(),
                lab.getId(),
                eq.getId(),
                OffsetDateTime.ofInstant(base, ZoneOffset.UTC),
                OffsetDateTime.ofInstant(base.plusSeconds(1800), ZoneOffset.UTC),
                OffsetDateTime.ofInstant(base.plusSeconds(7200), ZoneOffset.UTC),
                OffsetDateTime.ofInstant(base.plusSeconds(7200), ZoneOffset.UTC));

        jdbcTemplate.update("""
                INSERT INTO ordem_servico (
                    id_chamado, id_tecnico, diagnostico_tecnico, status_reparo,
                    data_inicio, pausa_iniciada_em, tempo_pausado_segundos, data_fim, atualizado_em
                ) VALUES (?, ?, 'Fonte trocada', 'FINALIZADO', ?, NULL, 3600, ?, ?)
                """,
                ch1Id,
                tecnico.getId(),
                OffsetDateTime.ofInstant(base, ZoneOffset.UTC),
                OffsetDateTime.ofInstant(base.plusSeconds(14_400), ZoneOffset.UTC),
                OffsetDateTime.ofInstant(base.plusSeconds(14_400), ZoneOffset.UTC));

        jdbcTemplate.update("""
                INSERT INTO chamado (
                    protocolo, categoria_problema, id_solicitante, id_lab_origem,
                    id_equipamento, tipo_chamado, prioridade, status_chamado,
                    descricao_justificativa, data_abertura, atualizado_em
                ) VALUES (?, 'REDE_INTERNET', ?, ?, ?, 'MANUTENCAO', 'ALTA', 'ABERTO',
                          'Sem rede', ?, ?)
                """,
                "CHM-DS2-" + suffix,
                admin.getId(),
                lab.getId(),
                eq.getId(),
                OffsetDateTime.ofInstant(base.plusSeconds(600), ZoneOffset.UTC),
                OffsetDateTime.ofInstant(base.plusSeconds(600), ZoneOffset.UTC));

        // Verifica precisão matemática de TMA (2.0h), triagem (30m) e MTTR líquido (3.0h) no bloco
        mockMvc.perform(get("/api/v1/dashboard/metricas")
                        .param("periodo", "MENSAL")
                        .param("bloco", bloco)
                        .param("categoriaEquipamento", "Servidor")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.semDados").value(false))
                .andExpect(jsonPath("$.totalChamados").value(2))
                .andExpect(jsonPath("$.chamadosAbertos").value(1))
                .andExpect(jsonPath("$.chamadosConcluidos").value(1))
                .andExpect(jsonPath("$.tmaMedioHoras").value(2.0))
                .andExpect(jsonPath("$.tempoTriagemMedioMinutos").value(30.0))
                .andExpect(jsonPath("$.mttrMedioHoras").value(3.0))
                .andExpect(jsonPath("$.tempoPausadoMedioHoras").value(1.0))
                .andExpect(jsonPath("$.porBloco[0].bloco").value(bloco));

        // 2. UC10-E1: bloco inexistente -> semDados = true + mensagem literal
        mockMvc.perform(get("/api/v1/dashboard/metricas")
                        .param("periodo", "MENSAL")
                        .param("bloco", "BLOCO-INEXISTENTE-" + suffix)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.semDados").value(true))
                .andExpect(jsonPath("$.mensagemEstadoVazio").value(DashboardMetricasView.MSG_UC10_E1_SEM_DADOS))
                .andExpect(jsonPath("$.totalChamados").value(0));

        // 3. Benchmark RNF-01: carga sintética de 1.050 chamados e 400 ordens de serviço -> P95 <= 2.000 ms
        int batchTotal = 1050;
        List<Object[]> batchChamados = new ArrayList<>(batchTotal);
        OffsetDateTime agoraOdt = OffsetDateTime.ofInstant(Instant.now().minusSeconds(1000), ZoneOffset.UTC);
        for (int i = 0; i < batchTotal; i++) {
            String st = (i < 400) ? "CONCLUIDO" : (i % 3 == 0 ? "EM_ATENDIMENTO" : "ABERTO");
            OffsetDateTime triagem = i < 700 ? agoraOdt.minusSeconds(3600) : null;
            OffsetDateTime fechamento = "CONCLUIDO".equals(st) ? agoraOdt : null;
            batchChamados.add(new Object[] {
                    "CHM-BN-" + suffix + "-" + i,
                    i % 2 == 0 ? "HARDWARE" : "SOFTWARE",
                    admin.getId(),
                    i < 700 ? tecnico.getId() : null,
                    lab.getId(),
                    eq.getId(),
                    i % 4 == 0 ? "CRITICA" : "MEDIA",
                    st,
                    "Carga RNF-01 item " + i,
                    agoraOdt.minusSeconds(7200),
                    triagem,
                    fechamento,
                    agoraOdt
            });
        }
        jdbcTemplate.batchUpdate("""
                INSERT INTO chamado (
                    protocolo, categoria_problema, id_solicitante, id_tecnico_atribuido,
                    id_lab_origem, id_equipamento, tipo_chamado, prioridade, status_chamado,
                    descricao_justificativa, data_abertura, data_triagem, data_fechamento, atualizado_em
                ) VALUES (?, ?, ?, ?, ?, ?, 'MANUTENCAO', ?, ?, ?, ?, ?, ?, ?)
                """,
                batchChamados,
                new int[] {
                        java.sql.Types.VARCHAR, java.sql.Types.VARCHAR, java.sql.Types.BIGINT, java.sql.Types.BIGINT,
                        java.sql.Types.BIGINT, java.sql.Types.BIGINT, java.sql.Types.VARCHAR, java.sql.Types.VARCHAR,
                        java.sql.Types.VARCHAR, java.sql.Types.TIMESTAMP_WITH_TIMEZONE,
                        java.sql.Types.TIMESTAMP_WITH_TIMEZONE, java.sql.Types.TIMESTAMP_WITH_TIMEZONE,
                        java.sql.Types.TIMESTAMP_WITH_TIMEZONE
                });

        List<Long> concluidosIds = jdbcTemplate.queryForList(
                "SELECT id_chamado FROM chamado WHERE protocolo LIKE ? AND status_chamado = 'CONCLUIDO' ORDER BY id_chamado ASC LIMIT 400",
                Long.class,
                "CHM-BN-" + suffix + "-%");
        assertThat(concluidosIds).hasSize(400);

        jdbcTemplate.batchUpdate("""
                INSERT INTO ordem_servico (
                    id_chamado, id_tecnico, diagnostico_tecnico, status_reparo,
                    data_inicio, pausa_iniciada_em, tempo_pausado_segundos, data_fim, atualizado_em
                ) VALUES (?, ?, 'Diagnóstico lote RNF-01', 'FINALIZADO', ?, NULL, 1200, ?, ?)
                """,
                concluidosIds,
                200,
                (PreparedStatement ps, Long cid) -> {
                    ps.setLong(1, cid);
                    ps.setLong(2, tecnico.getId());
                    ps.setObject(3, agoraOdt.minusSeconds(7200));
                    ps.setObject(4, agoraOdt);
                    ps.setObject(5, agoraOdt);
                });

        // Aquecimento + 20 execuções medindo latência P95
        List<Long> durationsMs = new ArrayList<>(20);
        for (int run = 0; run < 20; run++) {
            long startNs = System.nanoTime();
            mockMvc.perform(get("/api/v1/dashboard/metricas")
                            .param("periodo", "TODOS")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.totalChamados").isNumber());
            long elapsedMs = (System.nanoTime() - startNs) / 1_000_000L;
            durationsMs.add(elapsedMs);
        }

        Collections.sort(durationsMs);
        long p95Ms = durationsMs.get((int) Math.ceil(durationsMs.size() * 0.95) - 1);
        System.out.println("RNF-01 Benchmark (>= 1.050 chamados): amostras_ms=" + durationsMs + " p95_ms=" + p95Ms);
        assertThat(p95Ms).isLessThanOrEqualTo(2000L);
    }

    private Usuario criarUsuario(String prefix, PerfilAcesso perfil) {
        String id = shortId();
        return usuarioRepository.salvar(Usuario.criar(
                new NomeCompleto(prefix + " " + id),
                new MatriculaSiape("DS" + id),
                EmailInstitucional.of("ds." + id + "@ifce.edu.br", List.of("ifce.edu.br")),
                passwordEncoder.encode("Senha@123"),
                perfil,
                Instant.now()));
    }

    private String login(String login) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "Senha@123"}
                                """.formatted(login)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("accessToken").asString();
    }

    private String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
