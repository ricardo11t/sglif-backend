package ifce.sglif.backend.checklists;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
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
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class ChecklistIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private LaboratorioRepository laboratorioRepository;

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
    void fluxoCompletoChecklistUc05EGeracaoChamadosSemDuplicidadeUc05E1() throws Exception {
        String suffix = shortId();
        Usuario docente = criarUsuario("ChkDocente", PerfilAcesso.DOCENTE);
        Usuario tecnico = criarUsuario("ChkTecnico", PerfilAcesso.TECNICO);
        String docenteToken = login(docente.getEmailInstitucional().valor());
        String tecnicoToken = login(tecnico.getEmailInstitucional().valor());

        Laboratorio lab = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Checklist " + suffix, "CK-" + suffix, "301", "Informática", 30,
                StatusLaboratorio.ATIVO, null, Instant.now()));
        Laboratorio outroLab = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Externo " + suffix, "CE-" + suffix, "302", "Informática", 20,
                StatusLaboratorio.ATIVO, null, Instant.now()));

        Long eq1 = criarEquipamento(tecnicoToken, lab.getId(), "PAT-CK1-" + suffix, "Desktop");
        Long eq2 = criarEquipamento(tecnicoToken, lab.getId(), "PAT-CK2-" + suffix, "Monitor");
        Long eq3 = criarEquipamento(tecnicoToken, lab.getId(), "PAT-CK3-" + suffix, "Projetor");
        Long eqBloqueado = criarEquipamento(tecnicoToken, lab.getId(), "PAT-CK4-" + suffix, "Nobreak");
        Long eqOutroLab = criarEquipamento(tecnicoToken, outroLab.getId(), "PAT-CK5-" + suffix, "Switch");

        jdbcTemplate.update(
                "UPDATE equipamento_ativo SET status_operacional = 'EM_MANUTENCAO' WHERE id_equipamento = ?",
                eqBloqueado);

        // 1. Listar itens de aferição do lab: eqBloqueado aparece somente leitura (avaliavel = false)
        mockMvc.perform(get("/api/v1/checklists/laboratorios/{labId}/itens-afericao", lab.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[?(@.idEquipamento == " + eqBloqueado + ")].avaliavel")
                        .value(org.hamcrest.Matchers.contains(false)))
                .andExpect(jsonPath("$[?(@.idEquipamento == " + eq1 + ")].avaliavel")
                        .value(org.hamcrest.Matchers.contains(true)));

        // 2. Rejeita avaliar equipamento bloqueado ou de outro laboratório
        mockMvc.perform(post("/api/v1/checklists")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "itens": [
                                    {"idEquipamento": %d, "statusAvaliado": "OPERACIONAL"}
                                  ]
                                }
                                """.formatted(lab.getId(), eqBloqueado)))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(post("/api/v1/checklists")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "itens": [
                                    {"idEquipamento": %d, "statusAvaliado": "OPERACIONAL"}
                                  ]
                                }
                                """.formatted(lab.getId(), eqOutroLab)))
                .andExpect(status().isUnprocessableContent());

        // 3. Submissão válida: eq1 OPERACIONAL, eq2 COM_DEFEITO, eq3 AUSENTE (preserva OPERACIONAL - Q3)
        MvcResult chkRes = mockMvc.perform(post("/api/v1/checklists")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "observacoesGerais": "Vistoria de início do turno",
                                  "itens": [
                                    {"idEquipamento": %d, "statusAvaliado": "OPERACIONAL"},
                                    {"idEquipamento": %d, "statusAvaliado": "COM_DEFEITO", "observacaoTecnica": "Tela com faixa vertical"},
                                    {"idEquipamento": %d, "statusAvaliado": "AUSENTE", "observacaoTecnica": "Solicitado para auditório"}
                                  ]
                                }
                                """.formatted(lab.getId(), eq1, eq2, eq3)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.checklist.idResponsavel").value(docente.getId()))
                .andExpect(jsonPath("$.checklist.totalItens").value(3))
                .andExpect(jsonPath("$.checklist.totalOperacionais").value(1))
                .andExpect(jsonPath("$.checklist.totalDefeitos").value(1))
                .andExpect(jsonPath("$.checklist.totalAusentes").value(1))
                .andExpect(jsonPath("$.quantidadeFalhas").value(1))
                .andExpect(jsonPath("$.mensagemPopUpFalhas").value(
                        "Identificamos falhas em 1 equipamento(s). Deseja gerar chamados de manutenção automaticamente para estes itens?"))
                .andReturn();

        Long checklistId = objectMapper.readTree(chkRes.getResponse().getContentAsString())
                .get("checklist").get("id").asLong();

        // Verifica atualização de status dos equipamentos no banco (Q3)
        String statusEq2 = jdbcTemplate.queryForObject(
                "SELECT status_operacional FROM equipamento_ativo WHERE id_equipamento = ?",
                String.class, eq2);
        String statusEq3 = jdbcTemplate.queryForObject(
                "SELECT status_operacional FROM equipamento_ativo WHERE id_equipamento = ?",
                String.class, eq3);
        assertThat(statusEq2).isEqualTo("COM_DEFEITO");
        assertThat(statusEq3).isEqualTo("OPERACIONAL");

        // 4. Confirmar UC05-E1: gera chamado MANUTENCAO para eq2 (201)
        mockMvc.perform(post("/api/v1/checklists/{id}/gerar-chamados", checklistId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.chamadosCriados.length()").value(1))
                .andExpect(jsonPath("$.chamadosCriados[0].idEquipamento").value(eq2))
                .andExpect(jsonPath("$.chamadosCriados[0].protocolo").value(org.hamcrest.Matchers.startsWith("CHM-")))
                .andExpect(jsonPath("$.equipamentosIgnoradosJaAbertos.length()").value(0));

        // 5. Idempotência Q4: segunda chamada com chamado já aberto ignora duplicidade e retorna 200
        mockMvc.perform(post("/api/v1/checklists/{id}/gerar-chamados", checklistId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.chamadosCriados.length()").value(0))
                .andExpect(jsonPath("$.equipamentosIgnoradosJaAbertos[0]").value(eq2));

        // 6. Consultar histórico e detalhe
        mockMvc.perform(get("/api/v1/checklists")
                        .param("laboratorioId", String.valueOf(lab.getId()))
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(checklistId));

        mockMvc.perform(get("/api/v1/checklists/{id}", checklistId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.itens.length()").value(3));

        // 7. Auditoria registrada para CHECKLIST_AFERICAO
        Integer logsChecklist = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM log_auditoria
                WHERE entidade_afetada = 'CHECKLIST_AFERICAO' AND id_registro_afetado = ?
                """, Integer.class, checklistId);
        assertThat(logsChecklist).isEqualTo(3);
    }

    private Long criarEquipamento(String token, Long labId, String patrimonio, String categoria) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/equipamentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "numeroPatrimonio": "%s",
                                  "categoria": "%s"
                                }
                                """.formatted(labId, patrimonio, categoria)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private Usuario criarUsuario(String prefix, PerfilAcesso perfil) {
        String id = shortId();
        return usuarioRepository.salvar(Usuario.criar(
                new NomeCompleto(prefix + " " + id),
                new MatriculaSiape("CK" + id),
                EmailInstitucional.of("chk." + id + "@ifce.edu.br", List.of("ifce.edu.br")),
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
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.get("accessToken").asString();
    }

    private String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
