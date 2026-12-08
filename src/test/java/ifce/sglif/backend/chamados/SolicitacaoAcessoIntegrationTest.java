package ifce.sglif.backend.chamados;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
import ifce.sglif.backend.chamados.domain.Chamado;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.shared.application.SolicitacaoAcessoCriadaEvent;
import ifce.sglif.backend.shared.application.SolicitacaoAcessoDecididaEvent;
import ifce.sglif.backend.usuarios.domain.EmailInstitucional;
import ifce.sglif.backend.usuarios.domain.MatriculaSiape;
import ifce.sglif.backend.usuarios.domain.NomeCompleto;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import java.time.Instant;
import java.time.LocalDate;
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
class SolicitacaoAcessoIntegrationTest {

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
    void cicloCompletoUc04Uc04E1AprovacaoTemporariaRenovacaoIndeferimentoEAuditoria() throws Exception {
        String suffix = shortId();
        Usuario admin = criarUsuario("AdmSol", PerfilAcesso.ADMINISTRADOR);
        Usuario docente1 = criarUsuario("Doc1Sol", PerfilAcesso.DOCENTE);
        Usuario docente2 = criarUsuario("Doc2Sol", PerfilAcesso.DOCENTE);

        String adminToken = login(admin.getEmailInstitucional().valor());
        String doc1Token = login(docente1.getEmailInstitucional().valor());
        String doc2Token = login(docente2.getEmailInstitucional().valor());

        Laboratorio lab1 = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Acesso Extra " + suffix, "AE-" + suffix, "101", "Telemática", 24,
                StatusLaboratorio.ATIVO, null, Instant.now()));
        Laboratorio lab2 = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Indeferido " + suffix, "AI-" + suffix, "102", "Redes", 24,
                StatusLaboratorio.ATIVO, null, Instant.now()));

        LocalDate hoje = LocalDate.now();
        LocalDate fim = hoje.plusDays(15);

        // 1. Período inválido (fim < inicio) -> 422
        mockMvc.perform(post("/api/v1/solicitacoes-acesso")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "periodoAcessoInicio": "%s",
                                  "periodoAcessoFim": "%s",
                                  "justificativa": "Período invertido."
                                }
                                """.formatted(lab1.getId(), fim, hoje)))
                .andExpect(status().isUnprocessableContent());

        // 2. Docente cria solicitação UC04 válida -> 201 + protocolo + evento
        MvcResult sol1Res = mockMvc.perform(post("/api/v1/solicitacoes-acesso")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "periodoAcessoInicio": "%s",
                                  "periodoAcessoFim": "%s",
                                  "justificativa": "Projeto de pesquisa aplicada no semestre."
                                }
                                """.formatted(lab1.getId(), hoje, fim)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusChamado").value("ABERTO"))
                .andExpect(jsonPath("$.idLaboratorio").value(lab1.getId()))
                .andReturn();
        JsonNode sol1Json = objectMapper.readTree(sol1Res.getResponse().getContentAsString());
        long sol1Id = sol1Json.get("id").asLong();
        String sol1Proto = sol1Json.get("protocolo").asString();

        assertThat(applicationEvents.stream(SolicitacaoAcessoCriadaEvent.class)
                .anyMatch(ev -> ev.idChamado().equals(sol1Id) && ev.protocolo().equals(sol1Proto)))
                .isTrue();

        // 3. UC04-E1: duplicidade em aberto bloqueada com 422 literal
        mockMvc.perform(post("/api/v1/solicitacoes-acesso")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "periodoAcessoInicio": "%s",
                                  "periodoAcessoFim": "%s",
                                  "justificativa": "Tentativa duplicada."
                                }
                                """.formatted(lab1.getId(), hoje, fim)))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(Chamado.formatUc04E1(sol1Proto)));

        // Escopo de visibilidade: docente2 não enxerga solicitação de docente1
        mockMvc.perform(get("/api/v1/solicitacoes-acesso/{id}", sol1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc2Token))
                .andExpect(status().isForbidden());

        // 4. Administrador aprova -> CONCLUIDO + cria SOLICITACAO_TEMPORARIA em docente_laboratorio
        mockMvc.perform(post("/api/v1/solicitacoes-acesso/{id}/aprovar", sol1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("CONCLUIDO"))
                .andExpect(jsonPath("$.dataFechamento").isNotEmpty());

        assertThat(applicationEvents.stream(SolicitacaoAcessoDecididaEvent.class)
                .anyMatch(ev -> ev.idChamado().equals(sol1Id) && ev.aprovada()))
                .isTrue();

        // Laboratório aparece como vinculadoAoDocente = true para docente1
        mockMvc.perform(get("/api/v1/laboratorios")
                        .param("busca", lab1.getNomeIdentificacao())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].vinculadoAoDocente").value(true));

        // 5. Enquanto o vínculo temporário está vigente, nova solicitação é rejeitada (422)
        mockMvc.perform(post("/api/v1/solicitacoes-acesso")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "periodoAcessoInicio": "%s",
                                  "periodoAcessoFim": "%s",
                                  "justificativa": "Já possui acesso ativo."
                                }
                                """.formatted(lab1.getId(), hoje, fim)))
                .andExpect(status().isUnprocessableContent());

        // 6. Simula expiração do acesso temporário -> vinculadoAoDocente volta para false e renovação funciona sem conflito em uq_docente_lab_vinculo_ativo
        jdbcTemplate.update(
                """
                UPDATE docente_laboratorio
                SET data_inicio_acesso = ?, data_fim_acesso = ?
                WHERE id_docente = ? AND id_laboratorio = ? AND tipo_vinculo = 'SOLICITACAO_TEMPORARIA' AND ativo = TRUE
                """,
                hoje.minusDays(20), hoje.minusDays(1), docente1.getId(), lab1.getId());

        mockMvc.perform(get("/api/v1/laboratorios")
                        .param("busca", lab1.getNomeIdentificacao())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].vinculadoAoDocente").value(false));

        MvcResult renovRes = mockMvc.perform(post("/api/v1/solicitacoes-acesso")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "periodoAcessoInicio": "%s",
                                  "periodoAcessoFim": "%s",
                                  "justificativa": "Renovação após término do período anterior."
                                }
                                """.formatted(lab1.getId(), hoje, fim)))
                .andExpect(status().isCreated())
                .andReturn();
        long renovId = objectMapper.readTree(renovRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/solicitacoes-acesso/{id}/aprovar", renovId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("CONCLUIDO"));

        // 7. Fluxo de indeferimento (ADMIN exige motivo -> CANCELADO) e cancelamento pelo docente
        MvcResult sol2Res = mockMvc.perform(post("/api/v1/solicitacoes-acesso")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + doc1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "periodoAcessoInicio": "%s",
                                  "periodoAcessoFim": "%s",
                                  "justificativa": "Aula substituta."
                                }
                                """.formatted(lab2.getId(), hoje, fim)))
                .andExpect(status().isCreated())
                .andReturn();
        long sol2Id = objectMapper.readTree(sol2Res.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(post("/api/v1/solicitacoes-acesso/{id}/indeferir", sol2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivo": "   "}
                                """))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(post("/api/v1/solicitacoes-acesso/{id}/indeferir", sol2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivo": "Horário já ocupado por turma regular."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("CANCELADO"))
                .andExpect(jsonPath("$.motivoDecisao").value("Horário já ocupado por turma regular."));

        // Verifica trilha de auditoria para CHAMADO e DOCENTE_LABORATORIO
        Integer logsVinculo = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM log_auditoria WHERE entidade_afetada = 'DOCENTE_LABORATORIO'",
                Integer.class);
        assertThat(logsVinculo).isNotNull().isGreaterThanOrEqualTo(2);
    }

    private Usuario criarUsuario(String prefix, PerfilAcesso perfil) {
        String id = shortId();
        return usuarioRepository.salvar(Usuario.criar(
                new NomeCompleto(prefix + " " + id),
                new MatriculaSiape("SA" + id),
                EmailInstitucional.of("sa." + id + "@ifce.edu.br", List.of("ifce.edu.br")),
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
