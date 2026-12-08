package ifce.sglif.backend.chamados;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.shared.application.ChamadoAbertoComDocenteEvent;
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
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
@RecordApplicationEvents
class ChamadosTriagemIntegrationTest {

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

    @Autowired
    private ApplicationEvents applicationEvents;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void cicloCompletoUc11Rf24Uc07E1RbacVisibilidadeECancelamento() throws Exception {
        String suffix = shortId();
        Usuario tecnico = criarUsuario("TecChm", PerfilAcesso.TECNICO);
        Usuario docente = criarUsuario("DocChm", PerfilAcesso.DOCENTE);
        Usuario docenteOutro = criarUsuario("DocOut", PerfilAcesso.DOCENTE);
        Usuario docenteInativo = criarUsuario("DocIna", PerfilAcesso.DOCENTE);
        docenteInativo.inativar(Instant.now());
        usuarioRepository.salvar(docenteInativo);

        Usuario aluno1 = criarUsuario("Alu1", PerfilAcesso.ALUNO);
        Usuario aluno2 = criarUsuario("Alu2", PerfilAcesso.ALUNO);

        String tecnicoToken = login(tecnico.getEmailInstitucional().valor());
        String docenteToken = login(docente.getEmailInstitucional().valor());
        String docenteOutroToken = login(docenteOutro.getEmailInstitucional().valor());
        String aluno1Token = login(aluno1.getEmailInstitucional().valor());
        String aluno2Token = login(aluno2.getEmailInstitucional().valor());

        Laboratorio lab = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Chamados " + suffix, "LC-" + suffix, "201", "Redes", 25,
                StatusLaboratorio.ATIVO, null, Instant.now()));
        Laboratorio outroLab = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Outro " + suffix, "LO-" + suffix, "202", "Redes", 20,
                StatusLaboratorio.ATIVO, null, Instant.now()));

        Long eq1 = criarEquipamento(tecnicoToken, lab.getId(), "PAT-CH1-" + suffix, "Desktop");
        Long eq2 = criarEquipamento(tecnicoToken, lab.getId(), "PAT-CH2-" + suffix, "Switch");
        Long eqOutroLab = criarEquipamento(tecnicoToken, outroLab.getId(), "PAT-CH3-" + suffix, "Monitor");

        // 1. UC11-E1: ALUNO sem docente presente -> 422 com mensagem literal
        mockMvc.perform(post("/api/v1/chamados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLabOrigem": %d,
                                  "idEquipamento": %d,
                                  "categoriaProblema": "HARDWARE",
                                  "descricaoJustificativa": "Computador não liga."
                                }
                                """.formatted(lab.getId(), eq1)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(containsString(Chamado.MSG_UC11_E1_DOCENTE_OBRIGATORIO)));

        // Docente inativo ou perfil não docente -> 422
        mockMvc.perform(post("/api/v1/chamados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLabOrigem": %d,
                                  "idEquipamento": %d,
                                  "idDocentePresente": %d,
                                  "categoriaProblema": "HARDWARE",
                                  "descricaoJustificativa": "Teste docente inativo."
                                }
                                """.formatted(lab.getId(), eq1, docenteInativo.getId())))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(post("/api/v1/chamados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLabOrigem": %d,
                                  "idEquipamento": %d,
                                  "idDocentePresente": %d,
                                  "categoriaProblema": "HARDWARE",
                                  "descricaoJustificativa": "Teste perfil técnico."
                                }
                                """.formatted(lab.getId(), eq1, tecnico.getId())))
                .andExpect(status().isUnprocessableContent());

        // Equipamento pertencente a outro laboratório -> 422
        mockMvc.perform(post("/api/v1/chamados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLabOrigem": %d,
                                  "idEquipamento": %d,
                                  "idDocentePresente": %d,
                                  "categoriaProblema": "HARDWARE",
                                  "descricaoJustificativa": "Equipamento de outro lab."
                                }
                                """.formatted(lab.getId(), eqOutroLab, docente.getId())))
                .andExpect(status().isUnprocessableContent());

        // 2. UC11 válido por ALUNO com docente presente -> 201 + evento RF-24
        MvcResult abertoRes = mockMvc.perform(post("/api/v1/chamados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLabOrigem": %d,
                                  "idEquipamento": %d,
                                  "idDocentePresente": %d,
                                  "categoriaProblema": "HARDWARE",
                                  "descricaoJustificativa": "Fonte com ruído e desligamento."
                                }
                                """.formatted(lab.getId(), eq1, docente.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusChamado").value("ABERTO"))
                .andExpect(jsonPath("$.prioridade").value("MEDIA"))
                .andExpect(jsonPath("$.idDocentePresente").value(docente.getId()))
                .andReturn();

        JsonNode ch1Json = objectMapper.readTree(abertoRes.getResponse().getContentAsString());
        long ch1Id = ch1Json.get("id").asLong();
        String ch1Protocolo = ch1Json.get("protocolo").asString();
        assertThat(ch1Protocolo).matches("CHM-\\d{8}-\\d{3}");

        assertThat(applicationEvents.stream(ChamadoAbertoComDocenteEvent.class)
                .anyMatch(ev -> ev.idChamado().equals(ch1Id) && ev.idDocentePresente().equals(docente.getId())))
                .isTrue();

        // Chamado de Infraestrutura Geral do Laboratório (idEquipamento null) também permitido
        MvcResult infraRes = mockMvc.perform(post("/api/v1/chamados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLabOrigem": %d,
                                  "idEquipamento": null,
                                  "idDocentePresente": %d,
                                  "categoriaProblema": "ELETRICA_INFRA",
                                  "descricaoJustificativa": "Ar-condicionado sem energia na parede norte."
                                }
                                """.formatted(lab.getId(), docente.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.idEquipamento").isEmpty())
                .andReturn();
        long chInfraId = objectMapper.readTree(infraRes.getResponse().getContentAsString()).get("id").asLong();

        // 3. UC11-E2: duplicidade bloqueada com 422 + protocolo literal e opção marcada como indisponível
        mockMvc.perform(post("/api/v1/chamados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLabOrigem": %d,
                                  "idEquipamento": %d,
                                  "categoriaProblema": "HARDWARE",
                                  "descricaoJustificativa": "Segundo relato no mesmo PC."
                                }
                                """.formatted(lab.getId(), eq1)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(Chamado.formatUc11E2(ch1Protocolo)));

        MvcResult opcoesRes = mockMvc.perform(get("/api/v1/chamados/laboratorios/{labId}/equipamentos-opcoes", lab.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno2Token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode opcoes = objectMapper.readTree(opcoesRes.getResponse().getContentAsString());
        assertThat(opcoes).hasSize(2);
        for (JsonNode item : opcoes) {
            if (item.get("idEquipamento").asLong() == eq1) {
                assertThat(item.get("disponivelParaChamado").asBoolean()).isFalse();
                assertThat(item.get("protocoloChamadoAtivo").asString()).isEqualTo(ch1Protocolo);
            } else if (item.get("idEquipamento").asLong() == eq2) {
                assertThat(item.get("disponivelParaChamado").asBoolean()).isTrue();
            }
        }

        // 4. Escopo RBAC de visibilidade e ocultação de comentários internos
        mockMvc.perform(get("/api/v1/chamados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno2Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/v1/chamados/{id}", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno2Token))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/chamados/{id}", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteOutroToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/v1/chamados/{id}", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ch1Id));

        // Técnico posta COMENTARIO_INTERNO -> visível ao técnico, oculto a aluno e docente
        mockMvc.perform(post("/api/v1/chamados/{id}/comentarios", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mensagem": "Nota interna: verificar lote da fonte."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interacoes.length()").value(1))
                .andExpect(jsonPath("$.interacoes[0].tipoInteracao").value("COMENTARIO_INTERNO"));

        mockMvc.perform(get("/api/v1/chamados/{id}", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interacoes.length()").value(0));

        mockMvc.perform(get("/api/v1/chamados/{id}", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.interacoes.length()").value(0));

        // 5. UC07-E1 antes da triagem -> AGUARDANDO_INFORMACAO -> ABERTO após resposta do solicitante
        mockMvc.perform(post("/api/v1/chamados/{id}/solicitar-informacao", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mensagem": "Informe o número da bancada."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("AGUARDANDO_INFORMACAO"));

        mockMvc.perform(post("/api/v1/chamados/{id}/responder-informacao", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mensagem": "Tentativa indevida."}
                                """))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/chamados/{id}/responder-informacao", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mensagem": "Bancada 04, próximo à porta."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("ABERTO"))
                .andExpect(jsonPath("$.interacoes.length()").value(2));

        // 6. UC07 Triagem + RF-18 + UC07-E1 após triagem retornando a EM_ATENDIMENTO
        mockMvc.perform(patch("/api/v1/chamados/{id}/triar", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoriaProblema": "HARDWARE",
                                  "prioridade": "CRITICA",
                                  "idTecnicoAtribuido": %d
                                }
                                """.formatted(tecnico.getId())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("EM_ATENDIMENTO"))
                .andExpect(jsonPath("$.prioridade").value("CRITICA"))
                .andExpect(jsonPath("$.idTecnicoAtribuido").value(tecnico.getId()))
                .andExpect(jsonPath("$.dataTriagem").isNotEmpty());

        mockMvc.perform(post("/api/v1/chamados/{id}/solicitar-informacao", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mensagem": "O bip ocorre na inicialização?"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("AGUARDANDO_INFORMACAO"));

        mockMvc.perform(post("/api/v1/chamados/{id}/responder-informacao", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"mensagem": "Sim, 3 bips curtos."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("EM_ATENDIMENTO"));

        // 7. Cancelamento: solicitante pode cancelar em ABERTO; não pode após EM_ATENDIMENTO; OS vinculada bloqueia mesmo para técnico
        mockMvc.perform(post("/api/v1/chamados/{id}/cancelar", chInfraId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivoCancelamento": "Disjuntor religado pelo zelador."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("CANCELADO"));

        mockMvc.perform(post("/api/v1/chamados/{id}/cancelar", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + aluno1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivoCancelamento": "Não deveria cancelar em atendimento."}
                                """))
                .andExpect(status().isForbidden());

        // Abre OS 1:1 para ch1Id e verifica bloqueio de cancelamento quando OS vinculada
        mockMvc.perform(post("/api/v1/ordens-servico")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idChamado": %d}
                                """.formatted(ch1Id)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/chamados/{id}/cancelar", ch1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivoCancelamento": "Bloqueado por OS."}
                                """))
                .andExpect(status().isUnprocessableContent());

        Integer logsChamado = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM log_auditoria WHERE entidade_afetada = 'CHAMADO' AND id_registro_afetado = ?",
                Integer.class,
                ch1Id);
        assertThat(logsChamado).isNotNull().isGreaterThanOrEqualTo(3);
    }

    private Long criarEquipamento(String token, Long labId, String patrimonio, String categoria) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/equipamentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "numeroPatrimonio": "%s",
                                  "categoria": "%s",
                                  "fabricanteModelo": "Modelo Teste"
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
                new MatriculaSiape("CH" + id),
                EmailInstitucional.of("ch." + id + "@ifce.edu.br", List.of("ifce.edu.br")),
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
