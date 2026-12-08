package ifce.sglif.backend.laboratorios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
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
class LaboratoriosIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioRepository usuarioRepository;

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
    void crudLaboratorioConflitoFisicoEReativacaoDe05() throws Exception {
        Usuario admin = criarUsuario("LabAdmin", PerfilAcesso.ADMINISTRADOR, true);
        String adminToken = login(admin.getEmailInstitucional().valor(), "Senha@123");
        String suffix = shortId();
        String bloco = "B-" + suffix;
        String sala = "101";

        // Criar laboratório 1 ativo
        MvcResult createLab1 = mockMvc.perform(post("/api/v1/laboratorios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeIdentificacao": "Lab Redes %s",
                                  "bloco": "%s",
                                  "sala": "%s",
                                  "curso": "Redes de Computadores",
                                  "capacidadeAlunos": 30
                                }
                                """.formatted(suffix, bloco, sala)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusLaboratorio").value("ATIVO"))
                .andReturn();

        Long lab1Id = objectMapper.readTree(createLab1.getResponse().getContentAsString()).get("id").asLong();

        // UC02-E1: conflito ativo (case-insensitive + espaços)
        mockMvc.perform(post("/api/v1/laboratorios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeIdentificacao": "Lab Conflitante",
                                  "bloco": " %s ",
                                  "sala": " %s ",
                                  "capacidadeAlunos": 20
                                }
                                """.formatted(bloco.toLowerCase(), sala.toLowerCase())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "Espaço físico ocupado: O Bloco " + bloco + " - Sala " + sala + " já pertence ao Lab Redes " + suffix));

        // Atualizar dados do lab 1
        mockMvc.perform(put("/api/v1/laboratorios/{id}", lab1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeIdentificacao": "Lab Redes Atualizado %s",
                                  "bloco": "%s",
                                  "sala": "%s",
                                  "curso": "Engenharia de Computação",
                                  "capacidadeAlunos": 35
                                }
                                """.formatted(suffix, bloco, sala)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.capacidadeAlunos").value(35));

        // DE-05: inativar lab 1 libera o espaço físico
        mockMvc.perform(patch("/api/v1/laboratorios/{id}/status", lab1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"statusLaboratorio": "INATIVO", "previsaoRetorno": "2027-03-01"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusLaboratorio").value("INATIVO"))
                .andExpect(jsonPath("$.previsaoRetorno").value("2027-03-01"));

        // Criar lab 2 no mesmo bloco+sala agora permitido
        MvcResult createLab2 = mockMvc.perform(post("/api/v1/laboratorios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeIdentificacao": "Lab Novo %s",
                                  "bloco": "%s",
                                  "sala": "%s"
                                }
                                """.formatted(suffix, bloco, sala)))
                .andExpect(status().isCreated())
                .andReturn();

        Long lab2Id = objectMapper.readTree(createLab2.getResponse().getContentAsString()).get("id").asLong();

        // DE-05: reativar lab 1 enquanto lab 2 está ativo deve falhar com 409
        mockMvc.perform(patch("/api/v1/laboratorios/{id}/status", lab1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"statusLaboratorio": "ATIVO"}
                                """))
                .andExpect(status().isConflict());

        // Inativar lab 2 e reativar lab 1 com sucesso
        mockMvc.perform(patch("/api/v1/laboratorios/{id}/status", lab2Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"statusLaboratorio": "INATIVO"}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/laboratorios/{id}/status", lab1Id)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"statusLaboratorio": "ATIVO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusLaboratorio").value("ATIVO"))
                .andExpect(jsonPath("$.previsaoRetorno").isEmpty());
    }

    @Test
    void vinculosDocenteUc03EDisciplinaRf03() throws Exception {
        Usuario admin = criarUsuario("VincAdmin", PerfilAcesso.ADMINISTRADOR, true);
        Usuario docenteAtivo = criarUsuario("VincDocente", PerfilAcesso.DOCENTE, true);
        Usuario docenteInativo = criarUsuario("VincDocenteInativo", PerfilAcesso.DOCENTE, false);
        Usuario aluno = criarUsuario("VincAluno", PerfilAcesso.ALUNO, true);

        String adminToken = login(admin.getEmailInstitucional().valor(), "Senha@123");
        String docenteToken = login(docenteAtivo.getEmailInstitucional().valor(), "Senha@123");
        String suffix = shortId();

        MvcResult labRes = mockMvc.perform(post("/api/v1/laboratorios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeIdentificacao": "Lab Sistemas %s",
                                  "bloco": "BL-%s",
                                  "sala": "202"
                                }
                                """.formatted(suffix, suffix)))
                .andExpect(status().isCreated())
                .andReturn();
        Long labId = objectMapper.readTree(labRes.getResponse().getContentAsString()).get("id").asLong();

        // UC03-E1: docente inativo e usuário não-docente bloqueados com 422
        mockMvc.perform(post("/api/v1/laboratorios/{id}/vinculos", labId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idDocente": %d,
                                  "tipoVinculo": "RESPONSAVEL_DIRETO"
                                }
                                """.formatted(docenteInativo.getId())))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(
                        "Não é possível vincular: O docente selecionado possui restrições no cadastro"));

        mockMvc.perform(post("/api/v1/laboratorios/{id}/vinculos", labId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idDocente": %d,
                                  "tipoVinculo": "RESPONSAVEL_DIRETO"
                                }
                                """.formatted(aluno.getId())))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(
                        "Não é possível vincular: O docente selecionado possui restrições no cadastro"));

        // UC03: vincular docente ativo como RESPONSAVEL_DIRETO
        MvcResult vinculoRes = mockMvc.perform(post("/api/v1/laboratorios/{id}/vinculos", labId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idDocente": %d,
                                  "tipoVinculo": "RESPONSAVEL_DIRETO"
                                }
                                """.formatted(docenteAtivo.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.tipoVinculo").value("RESPONSAVEL_DIRETO"))
                .andReturn();
        Long vinculoId = objectMapper.readTree(vinculoRes.getResponse().getContentAsString()).get("id").asLong();

        // Duplicidade de vínculo ativo -> 409
        mockMvc.perform(post("/api/v1/laboratorios/{id}/vinculos", labId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idDocente": %d,
                                  "tipoVinculo": "RESPONSAVEL_DIRETO"
                                }
                                """.formatted(docenteAtivo.getId())))
                .andExpect(status().isConflict());

        // Docente vê flag vinculadoAoDocente = true
        mockMvc.perform(get("/api/v1/laboratorios")
                        .param("busca", suffix)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].vinculadoAoDocente").value(true));

        // Revogar vínculo direto -> soft delete
        mockMvc.perform(patch("/api/v1/laboratorios/{id}/vinculos/{idVinculo}/revogar", labId, vinculoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/laboratorios")
                        .param("busca", suffix)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].vinculadoAoDocente").value(false));

        // RF-03: cadastrar disciplina cria vínculo DISCIPLINA automático
        MvcResult discRes = mockMvc.perform(post("/api/v1/disciplinas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigo": "INF-%s",
                                  "nome": "Sistemas Operacionais",
                                  "periodoLetivo": "2026.2",
                                  "idDocente": %d,
                                  "idLaboratorio": %d
                                }
                                """.formatted(suffix, docenteAtivo.getId(), labId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativo").value(true))
                .andReturn();
        Long discId = objectMapper.readTree(discRes.getResponse().getContentAsString()).get("id").asLong();

        // Verificar vínculo automático ativo no laboratório
        mockMvc.perform(get("/api/v1/laboratorios/{id}/vinculos", labId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].tipoVinculo").value("DISCIPLINA"))
                .andExpect(jsonPath("$[0].idDisciplina").value(discId));

        mockMvc.perform(get("/api/v1/laboratorios")
                        .param("busca", suffix)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].vinculadoAoDocente").value(true));

        // Encerrar disciplina revoga vínculo automático
        mockMvc.perform(patch("/api/v1/disciplinas/{id}/encerrar", discId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        Integer ativosDisciplina = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM docente_laboratorio
                WHERE id_disciplina = ? AND ativo = TRUE
                """, Integer.class, discId);
        assertThat(ativosDisciplina).isZero();
    }

    private Usuario criarUsuario(String prefix, PerfilAcesso perfil, boolean ativo) {
        String id = shortId();
        Instant now = Instant.now();
        Usuario u = Usuario.criar(
                new NomeCompleto(prefix + " " + id),
                new MatriculaSiape("LB" + id),
                EmailInstitucional.of("lab." + id + "@ifce.edu.br", List.of("ifce.edu.br")),
                passwordEncoder.encode("Senha@123"),
                perfil,
                now);
        if (!ativo) {
            u.inativar(now);
        }
        return usuarioRepository.salvar(u);
    }

    private String login(String login, String senha) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "%s"}
                                """.formatted(login, senha)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode root = objectMapper.readTree(res.getResponse().getContentAsString());
        return root.get("accessToken").asString();
    }

    private String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
