package ifce.sglif.backend.dashboard;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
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
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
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
class Rnf01LoadPerformanceIntegrationTest {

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
    void deveSustentarCargaConcorrenteNoDashboardComMaisDeMilChamadosAbaixoDeDoisSegundosP95() throws Exception {
        String suffix = shortId();
        Usuario admin = criarUsuario("AdmLoad", PerfilAcesso.ADMINISTRADOR);
        Usuario tecnico = criarUsuario("TecLoad", PerfilAcesso.TECNICO);
        String adminToken = login(admin.getEmailInstitucional().valor());

        Laboratorio lab = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Load " + suffix, "BLK-LD-" + suffix, "501", "Redes", 35,
                StatusLaboratorio.ATIVO, null, Instant.now()));
        EquipamentoAtivo eq = equipamentoRepository.salvar(EquipamentoAtivo.criar(
                lab.getId(), "PAT-LD-" + suffix, null, "Switch", "Cisco Catalyst", Instant.now()));

        OffsetDateTime agoraOdt = OffsetDateTime.now(ZoneOffset.UTC);
        int batchTotal = 1100;
        List<Object[]> batchChamados = new ArrayList<>(batchTotal);
        for (int i = 0; i < batchTotal; i++) {
            String st = (i < 450) ? "CONCLUIDO" : (i % 3 == 0 ? "EM_ATENDIMENTO" : "ABERTO");
            OffsetDateTime triagem = i < 750 ? agoraOdt.minusSeconds(3600) : null;
            OffsetDateTime fechamento = "CONCLUIDO".equals(st) ? agoraOdt : null;
            batchChamados.add(new Object[] {
                    "CHM-LD-" + suffix + "-" + i,
                    i % 2 == 0 ? "REDE_INTERNET" : "HARDWARE",
                    admin.getId(),
                    i < 750 ? tecnico.getId() : null,
                    lab.getId(),
                    eq.getId(),
                    i % 5 == 0 ? "CRITICA" : "ALTA",
                    st,
                    "Carga concorrente RNF-01 #" + i,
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
                "SELECT id_chamado FROM chamado WHERE protocolo LIKE ? AND status_chamado = 'CONCLUIDO' ORDER BY id_chamado ASC LIMIT 450",
                Long.class,
                "CHM-LD-" + suffix + "-%");
        assertThat(concluidosIds).hasSize(450);

        jdbcTemplate.batchUpdate("""
                INSERT INTO ordem_servico (
                    id_chamado, id_tecnico, diagnostico_tecnico, status_reparo,
                    data_inicio, pausa_iniciada_em, tempo_pausado_segundos, data_fim, atualizado_em
                ) VALUES (?, ?, 'Diagnóstico concorrente RNF-01', 'FINALIZADO', ?, NULL, 900, ?, ?)
                """,
                concluidosIds,
                225,
                (PreparedStatement ps, Long cid) -> {
                    ps.setLong(1, cid);
                    ps.setLong(2, tecnico.getId());
                    ps.setObject(3, agoraOdt.minusSeconds(7200));
                    ps.setObject(4, agoraOdt);
                    ps.setObject(5, agoraOdt);
                });

        // Aquecimento
        mockMvc.perform(get("/api/v1/dashboard/metricas")
                        .param("periodo", "TODOS")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        int threads = 16;
        int requestsPerThread = 4;
        int totalRequests = threads * requestsPerThread;
        CountDownLatch ready = new CountDownLatch(threads);
        CountDownLatch start = new CountDownLatch(1);
        List<Long> latenciesMs = Collections.synchronizedList(new ArrayList<>(totalRequests));

        try (ExecutorService pool = Executors.newFixedThreadPool(threads)) {
            List<Future<Void>> futures = new ArrayList<>(threads);
            for (int t = 0; t < threads; t++) {
                Callable<Void> task = () -> {
                    ready.countDown();
                    start.await();
                    for (int r = 0; r < requestsPerThread; r++) {
                        long t0 = System.nanoTime();
                        mockMvc.perform(get("/api/v1/dashboard/metricas")
                                        .param("periodo", "TODOS")
                                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.totalChamados").isNumber());
                        latenciesMs.add((System.nanoTime() - t0) / 1_000_000L);
                    }
                    return null;
                };
                futures.add(pool.submit(task));
            }
            ready.await();
            start.countDown();
            for (Future<Void> f : futures) {
                f.get();
            }
        }

        assertThat(latenciesMs).hasSize(totalRequests);
        Collections.sort(latenciesMs);
        long p95Ms = latenciesMs.get((int) Math.ceil(latenciesMs.size() * 0.95) - 1);
        long maxMs = latenciesMs.getLast();
        System.out.println("RNF-01 Concurrent Load (16 threads x 4 reqs, >=1100 chamados): p95_ms="
                + p95Ms + " max_ms=" + maxMs);
        assertThat(p95Ms).isLessThanOrEqualTo(2000L);
    }

    private Usuario criarUsuario(String prefix, PerfilAcesso perfil) {
        String id = shortId();
        return usuarioRepository.salvar(Usuario.criar(
                new NomeCompleto(prefix + " " + id),
                new MatriculaSiape("LD" + id),
                EmailInstitucional.of("ld." + id + "@ifce.edu.br", List.of("ifce.edu.br")),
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
