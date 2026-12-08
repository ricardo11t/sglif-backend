package ifce.sglif.backend.inventario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
import ifce.sglif.backend.chamados.domain.ProtocoloGeneratorPort;
import ifce.sglif.backend.inventario.domain.TagInternaGeneratorPort;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.usuarios.domain.EmailInstitucional;
import ifce.sglif.backend.usuarios.domain.MatriculaSiape;
import ifce.sglif.backend.usuarios.domain.NomeCompleto;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class InventarioMovimentacaoIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private LaboratorioRepository laboratorioRepository;

    @Autowired
    private TagInternaGeneratorPort tagInternaGenerator;

    @Autowired
    private ProtocoloGeneratorPort protocoloGenerator;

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
    void deveGerarTagInternaEProtocoloSemColisoesEmConcorrencia() throws Exception {
        LocalDate dataRef = LocalDate.of(2026, 12, 8);
        try (ExecutorService pool = Executors.newFixedThreadPool(8)) {
            List<Callable<String>> tagTasks = new ArrayList<>();
            List<Callable<String>> protocoloTasks = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                tagTasks.add(tagInternaGenerator::gerarProximaTag);
                protocoloTasks.add(() -> protocoloGenerator.proximoProtocolo(dataRef));
            }
            List<Future<String>> tagFutures = pool.invokeAll(tagTasks);
            List<Future<String>> protoFutures = pool.invokeAll(protocoloTasks);

            Set<String> tags = new HashSet<>();
            for (Future<String> f : tagFutures) {
                tags.add(f.get());
            }
            Set<String> protocolos = new HashSet<>();
            for (Future<String> f : protoFutures) {
                protocolos.add(f.get());
            }

            assertThat(tags).hasSize(12);
            assertThat(tags).allMatch(t -> t.startsWith("SGLIF-TAG-"));
            assertThat(protocolos).hasSize(12);
            assertThat(protocolos).allMatch(p -> p.startsWith("CHM-20261208-"));
        }
    }

    @Test
    void cicloCompletoInventarioMovimentacaoUc06EAuditoria() throws Exception {
        String suffix = shortId();
        Usuario admin = criarUsuario("InvAdmin", PerfilAcesso.ADMINISTRADOR);
        Usuario tecnico = criarUsuario("InvTecnico", PerfilAcesso.TECNICO);
        String adminToken = login(admin.getEmailInstitucional().valor());
        String tecnicoToken = login(tecnico.getEmailInstitucional().valor());

        Laboratorio labA = criarLab("Lab Inv A " + suffix, "IA-" + suffix, "101", StatusLaboratorio.ATIVO);
        Laboratorio labB = criarLab("Lab Inv B " + suffix, "IB-" + suffix, "102", StatusLaboratorio.ATIVO);
        Laboratorio labInativo = criarLab("Lab Inv Inativo " + suffix, "IC-" + suffix, "103", StatusLaboratorio.INATIVO);

        // 1. Cadastro sem patrimônio gera tag_interna automaticamente (RF-08)
        MvcResult createSemPat = mockMvc.perform(post("/api/v1/equipamentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "numeroPatrimonio": "   ",
                                  "categoria": "Monitor",
                                  "fabricanteModelo": "Dell P2422H"
                                }
                                """.formatted(labA.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tagInterna").value(org.hamcrest.Matchers.startsWith("SGLIF-TAG-")))
                .andExpect(jsonPath("$.numeroPatrimonio").isEmpty())
                .andExpect(jsonPath("$.statusOperacional").value("OPERACIONAL"))
                .andReturn();

        JsonNode semPatJson = objectMapper.readTree(createSemPat.getResponse().getContentAsString());
        Long eqTagId = semPatJson.get("id").asLong();
        String tagGerada = semPatJson.get("tagInterna").asString();

        // 2. Atualização posterior preenchendo numeroPatrimonio oficial preserva tag_interna (Q2)
        String patOficial = "PAT-" + suffix;
        mockMvc.perform(put("/api/v1/equipamentos/{id}", eqTagId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "numeroPatrimonio": "%s",
                                  "categoria": "Monitor LED",
                                  "fabricanteModelo": "Dell P2422H 24"
                                }
                                """.formatted(patOficial)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.numeroPatrimonio").value(patOficial))
                .andExpect(jsonPath("$.tagInterna").value(tagGerada));

        // 3. Cadastro com patrimônio duplicado retorna 409
        mockMvc.perform(post("/api/v1/equipamentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "numeroPatrimonio": "%s",
                                  "categoria": "Monitor",
                                  "fabricanteModelo": "Duplicado"
                                }
                                """.formatted(labA.getId(), patOficial)))
                .andExpect(status().isConflict());

        // 4. Segundo equipamento sem patrimônio NÃO colide (normalização "" -> NULL em numero_patrimonio)
        MvcResult createSegundoSemPat = mockMvc.perform(post("/api/v1/equipamentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "categoria": "Switch",
                                  "fabricanteModelo": "TP-Link 24P"
                                }
                                """.formatted(labA.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tagInterna").value(org.hamcrest.Matchers.startsWith("SGLIF-TAG-")))
                .andReturn();
        Long eqSwitchId = objectMapper.readTree(createSegundoSemPat.getResponse().getContentAsString())
                .get("id").asLong();

        // 5. UC06-E1: tentativa de movimentação para laboratório INATIVO -> 422 com mensagem literal
        mockMvc.perform(post("/api/v1/movimentacoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idEquipamento": %d,
                                  "idLaboratorioDestino": %d,
                                  "justificativa": "Teste destino inativo"
                                }
                                """.formatted(eqTagId, labInativo.getId())))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(
                        "Operação cancelada: O laboratório de destino está inativo para manutenção ou reformas"));

        // 6. UC06: movimentação válida A -> B gera chamado MOVIMENTACAO e põe equipamento EM_TRANSFERENCIA na origem
        MvcResult movRes = mockMvc.perform(post("/api/v1/movimentacoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idEquipamento": %d,
                                  "idLaboratorioDestino": %d,
                                  "justificativa": "Necessidade na aula de redes."
                                }
                                """.formatted(eqTagId, labB.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.protocolo").value(org.hamcrest.Matchers.startsWith("CHM-")))
                .andExpect(jsonPath("$.statusChamado").value("ABERTO"))
                .andExpect(jsonPath("$.idLabOrigem").value(labA.getId()))
                .andExpect(jsonPath("$.idLabDestino").value(labB.getId()))
                .andReturn();
        Long chamadoMovId = objectMapper.readTree(movRes.getResponse().getContentAsString())
                .get("idChamado").asLong();

        mockMvc.perform(get("/api/v1/equipamentos/{id}", eqTagId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusOperacional").value("EM_TRANSFERENCIA"))
                .andExpect(jsonPath("$.idLaboratorio").value(labA.getId()))
                .andExpect(jsonPath("$.idChamadoMovimentacaoAtiva").value(chamadoMovId));

        // 7. Confirmar recebimento no destino conclui chamado, atualiza laboratório e restaura OPERACIONAL
        mockMvc.perform(post("/api/v1/movimentacoes/{id}/confirmar-recebimento", chamadoMovId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("CONCLUIDO"))
                .andExpect(jsonPath("$.dataFechamento").isNotEmpty());

        mockMvc.perform(get("/api/v1/equipamentos/{id}", eqTagId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusOperacional").value("OPERACIONAL"))
                .andExpect(jsonPath("$.idLaboratorio").value(labB.getId()));

        // 8. Cancelamento de movimentação exige motivo e devolve ativo a OPERACIONAL na origem
        MvcResult movCancelRes = mockMvc.perform(post("/api/v1/movimentacoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idEquipamento": %d,
                                  "idLaboratorioDestino": %d,
                                  "justificativa": "Remanejamento temporário."
                                }
                                """.formatted(eqSwitchId, labB.getId())))
                .andExpect(status().isCreated())
                .andReturn();
        Long chamadoCancelId = objectMapper.readTree(movCancelRes.getResponse().getContentAsString())
                .get("idChamado").asLong();

        mockMvc.perform(post("/api/v1/movimentacoes/{id}/cancelar", chamadoCancelId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivoCancelamento\": \"   \"}"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/v1/movimentacoes/{id}/cancelar", chamadoCancelId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivoCancelamento\": \"Equipamento permanecerá no laboratório A.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("CANCELADO"))
                .andExpect(jsonPath("$.motivoCancelamento").value("Equipamento permanecerá no laboratório A."));

        mockMvc.perform(get("/api/v1/equipamentos/{id}", eqSwitchId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusOperacional").value("OPERACIONAL"))
                .andExpect(jsonPath("$.idLaboratorio").value(labA.getId()));

        // 9. UC06-E2: equipamento em manutenção (status EM_MANUTENCAO ou OS aberta) bloqueia movimentação e baixa
        MvcResult eqManRes = mockMvc.perform(post("/api/v1/equipamentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "numeroPatrimonio": "PAT-MAN-%s",
                                  "categoria": "Projetor"
                                }
                                """.formatted(labA.getId(), suffix)))
                .andExpect(status().isCreated())
                .andReturn();
        Long eqManId = objectMapper.readTree(eqManRes.getResponse().getContentAsString()).get("id").asLong();
        jdbcTemplate.update(
                "UPDATE equipamento_ativo SET status_operacional = 'EM_MANUTENCAO' WHERE id_equipamento = ?",
                eqManId);

        mockMvc.perform(post("/api/v1/movimentacoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idEquipamento": %d,
                                  "idLaboratorioDestino": %d,
                                  "justificativa": "Tentativa em manutenção"
                                }
                                """.formatted(eqManId, labB.getId())))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(
                        "Este item não pode ser movido pois encontra-se sob manutenção técnica"));

        mockMvc.perform(patch("/api/v1/equipamentos/{id}/inativar", eqManId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isUnprocessableContent());

        // 10. UC06-E2 também via ordem_servico aberta em equipamento ainda OPERACIONAL
        Long chamadoOsId = jdbcTemplate.queryForObject("""
                INSERT INTO chamado (protocolo, id_solicitante, id_lab_origem, id_equipamento, tipo_chamado, status_chamado, descricao_justificativa)
                VALUES (?, ?, ?, ?, 'MANUTENCAO', 'EM_ATENDIMENTO', 'OS aberta teste E2')
                RETURNING id_chamado
                """, Long.class, "CHM-OS-" + suffix, tecnico.getId(), labA.getId(), eqSwitchId);
        jdbcTemplate.update("""
                INSERT INTO ordem_servico (id_chamado, id_tecnico, status_reparo)
                VALUES (?, ?, 'EM_REPARO')
                """, chamadoOsId, tecnico.getId());

        mockMvc.perform(post("/api/v1/movimentacoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idEquipamento": %d,
                                  "idLaboratorioDestino": %d,
                                  "justificativa": "Bloqueado por OS aberta"
                                }
                                """.formatted(eqSwitchId, labB.getId())))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(
                        "Este item não pode ser movido pois encontra-se sob manutenção técnica"));

        // 11. Soft delete por ADMINISTRADOR e trilha de auditoria (RNF-04)
        mockMvc.perform(patch("/api/v1/equipamentos/{id}/inativar", eqTagId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusOperacional").value("INATIVO"))
                .andExpect(jsonPath("$.excluidoEm").isNotEmpty());

        Integer logsEquipamento = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM log_auditoria
                WHERE entidade_afetada = 'EQUIPAMENTO_ATIVO' AND id_registro_afetado = ?
                """, Integer.class, eqTagId);
        assertThat(logsEquipamento).isGreaterThanOrEqualTo(5);
    }

    private Laboratorio criarLab(String nome, String bloco, String sala, StatusLaboratorio status) {
        return laboratorioRepository.salvar(Laboratorio.criar(
                nome, bloco, sala, "Computação", 25, status, null, Instant.now()));
    }

    private Usuario criarUsuario(String prefix, PerfilAcesso perfil) {
        String id = shortId();
        return usuarioRepository.salvar(Usuario.criar(
                new NomeCompleto(prefix + " " + id),
                new MatriculaSiape("IV" + id),
                EmailInstitucional.of("inv." + id + "@ifce.edu.br", List.of("ifce.edu.br")),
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
