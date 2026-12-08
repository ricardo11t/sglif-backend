package ifce.sglif.backend.shared;

import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.laboratorios.domain.TipoVinculo;
import ifce.sglif.backend.laboratorios.domain.VinculoDocente;
import ifce.sglif.backend.laboratorios.domain.VinculoDocenteRepository;
import ifce.sglif.backend.usuarios.domain.EmailInstitucional;
import ifce.sglif.backend.usuarios.domain.MatriculaSiape;
import ifce.sglif.backend.usuarios.domain.NomeCompleto;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import jakarta.servlet.http.Cookie;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.AbstractMockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Verifies the full Phase 1 RBAC matrix (RNF-02) across Anonymous, ALUNO, DOCENTE, TECNICO, ADMINISTRADOR,
 * and an inactivated account holding a previously issued JWT.
 */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class RbacMatrixIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private LaboratorioRepository laboratorioRepository;

    @Autowired
    private VinculoDocenteRepository vinculoDocenteRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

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
    void enforceRbacMatrixAcrossAllPhase1Endpoints() throws Exception {
        String suffix = shortId();
        Usuario admin = criarUsuario("RbacAdmin", PerfilAcesso.ADMINISTRADOR);
        Usuario docente = criarUsuario("RbacDocente", PerfilAcesso.DOCENTE);
        Usuario tecnico = criarUsuario("RbacTecnico", PerfilAcesso.TECNICO);
        Usuario aluno = criarUsuario("RbacAluno", PerfilAcesso.ALUNO);
        Usuario paraInativar = criarUsuario("RbacRevogado", PerfilAcesso.TECNICO);

        String adminToken = login(admin.getEmailInstitucional().valor());
        String docenteToken = login(docente.getEmailInstitucional().valor());
        String tecnicoToken = login(tecnico.getEmailInstitucional().valor());
        String alunoToken = login(aluno.getEmailInstitucional().valor());
        String revogadoToken = login(paraInativar.getEmailInstitucional().valor());

        // Inativa conta para validar resposta 401 imediata em todas as rotas protegidas
        paraInativar.inativar(Instant.now());
        usuarioRepository.salvar(paraInativar);

        Laboratorio lab = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab RBAC " + suffix,
                "RB-" + suffix,
                "101",
                "Sistemas",
                25,
                StatusLaboratorio.ATIVO,
                null,
                Instant.now()));

        VinculoDocente vinculo = vinculoDocenteRepository.salvar(VinculoDocente.criar(
                docente.getId(),
                lab.getId(),
                null,
                TipoVinculo.RESPONSAVEL_DIRETO,
                null,
                null,
                Instant.now()));

        // 1. Auth endpoints públicos: /login e /refresh sem Bearer
        MvcResult loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "Senha@123"}
                                """.formatted(aluno.getEmailInstitucional().valor())))
                .andExpect(status().isOk())
                .andReturn();
        Cookie refreshCookie = loginRes.getResponse().getCookie("sglif_refresh_token");
        mockMvc.perform(post("/api/v1/auth/refresh").cookie(refreshCookie))
                .andExpect(status().isOk());

        // 2. Auth endpoints autenticados: /me, /logout, /alterar-senha bloqueados para anônimo e inativo
        assertAnonymous401AndInactive401(() -> get("/api/v1/auth/me"), revogadoToken);
        assertAnonymous401AndInactive401(() -> post("/api/v1/auth/logout"), revogadoToken);
        assertAnonymous401AndInactive401(() -> post("/api/v1/auth/alterar-senha")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"senhaAtual\":\"Senha@123\",\"novaSenha\":\"NovaSenha@123\"}"), revogadoToken);
        for (String token : List.of(alunoToken, docenteToken, tecnicoToken, adminToken)) {
            mockMvc.perform(get("/api/v1/auth/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
        }

        // 3. GET /api/v1/usuarios/docentes-ativos -> todos os 4 perfis permitidos
        assertAnonymous401AndInactive401(() -> get("/api/v1/usuarios/docentes-ativos"), revogadoToken);
        for (String token : List.of(alunoToken, docenteToken, tecnicoToken, adminToken)) {
            mockMvc.perform(get("/api/v1/usuarios/docentes-ativos")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
        }

        // 4. Demais endpoints /api/v1/usuarios/** -> apenas ADMINISTRADOR
        assertAdminOnly(() -> get("/api/v1/usuarios"), alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(get("/api/v1/usuarios").header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        assertAdminOnly(() -> get("/api/v1/usuarios/{id}", docente.getId()),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(get("/api/v1/usuarios/{id}", docente.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        String novoUsuarioJson = """
                {
                  "nomeCompleto": "Novo Usuario RBAC %s",
                  "matriculaSiape": "NRB%s",
                  "emailInstitucional": "novo.rbac.%s@ifce.edu.br",
                  "perfilAcesso": "ALUNO",
                  "senha": "Senha@123"
                }
                """.formatted(suffix, suffix, suffix);
        assertAdminOnly(() -> post("/api/v1/usuarios").contentType(MediaType.APPLICATION_JSON).content(novoUsuarioJson),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        MvcResult createdUser = mockMvc.perform(post("/api/v1/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(novoUsuarioJson))
                .andExpect(status().isCreated())
                .andReturn();
        Long createdUserId = objectMapper.readTree(createdUser.getResponse().getContentAsString()).get("id").asLong();

        String updateUsuarioJson = """
                {
                  "nomeCompleto": "Usuario RBAC Editado %s",
                  "matriculaSiape": "NRB%s",
                  "emailInstitucional": "novo.rbac.%s@ifce.edu.br",
                  "perfilAcesso": "ALUNO"
                }
                """.formatted(suffix, suffix, suffix);
        assertAdminOnly(() -> put("/api/v1/usuarios/{id}", createdUserId)
                        .contentType(MediaType.APPLICATION_JSON).content(updateUsuarioJson),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(put("/api/v1/usuarios/{id}", createdUserId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateUsuarioJson))
                .andExpect(status().isOk());

        assertAdminOnly(() -> patch("/api/v1/usuarios/{id}/status", createdUserId)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"statusConta\":\"INATIVO\"}"),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(patch("/api/v1/usuarios/{id}/status", createdUserId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"statusConta\":\"INATIVO\"}"))
                .andExpect(status().isOk());

        String csvPayload = "nome_completo,matricula_siape,email_institucional,perfil_acesso,senha\n"
                + "Lote RBAC " + suffix + ",LRB" + suffix + ",lote.rbac." + suffix + "@aluno.ifce.edu.br,ALUNO,Senha@123\n";
        MockMultipartFile csvFile = new MockMultipartFile(
                "file", "rbac.csv", "text/csv", csvPayload.getBytes(StandardCharsets.UTF_8));
        assertAdminOnly(() -> multipart("/api/v1/usuarios/importacao").file(csvFile),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(multipart("/api/v1/usuarios/importacao")
                        .file(csvFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isCreated());

        // 5. GET /api/v1/laboratorios -> todos os 4 perfis
        assertAnonymous401AndInactive401(() -> get("/api/v1/laboratorios"), revogadoToken);
        for (String token : List.of(alunoToken, docenteToken, tecnicoToken, adminToken)) {
            mockMvc.perform(get("/api/v1/laboratorios").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
        }

        // 6. GET /api/v1/laboratorios/{id} e /{id}/vinculos -> DOCENTE, TECNICO, ADMIN (ALUNO -> 403)
        assertAnonymous401AndInactive401(() -> get("/api/v1/laboratorios/{id}", lab.getId()), revogadoToken);
        mockMvc.perform(get("/api/v1/laboratorios/{id}", lab.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        for (String token : List.of(docenteToken, tecnicoToken, adminToken)) {
            mockMvc.perform(get("/api/v1/laboratorios/{id}", lab.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
        }

        assertAnonymous401AndInactive401(() -> get("/api/v1/laboratorios/{id}/vinculos", lab.getId()), revogadoToken);
        mockMvc.perform(get("/api/v1/laboratorios/{id}/vinculos", lab.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        for (String token : List.of(docenteToken, tecnicoToken, adminToken)) {
            mockMvc.perform(get("/api/v1/laboratorios/{id}/vinculos", lab.getId())
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
        }

        // 7. POST/PUT/PATCH /api/v1/laboratorios/** -> apenas ADMINISTRADOR
        String createLabJson = """
                {
                  "nomeIdentificacao": "Lab Novo RBAC %s",
                  "bloco": "RB2-%s",
                  "sala": "202"
                }
                """.formatted(suffix, suffix);
        assertAdminOnly(() -> post("/api/v1/laboratorios").contentType(MediaType.APPLICATION_JSON).content(createLabJson),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        MvcResult createdLab = mockMvc.perform(post("/api/v1/laboratorios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createLabJson))
                .andExpect(status().isCreated())
                .andReturn();
        Long createdLabId = objectMapper.readTree(createdLab.getResponse().getContentAsString()).get("id").asLong();

        assertAdminOnly(() -> put("/api/v1/laboratorios/{id}", createdLabId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createLabJson),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(put("/api/v1/laboratorios/{id}", createdLabId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createLabJson))
                .andExpect(status().isOk());

        assertAdminOnly(() -> patch("/api/v1/laboratorios/{id}/status", createdLabId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"statusLaboratorio\":\"INATIVO\"}"),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(patch("/api/v1/laboratorios/{id}/status", createdLabId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"statusLaboratorio\":\"INATIVO\"}"))
                .andExpect(status().isOk());

        assertAdminOnly(() -> post("/api/v1/laboratorios/{id}/vinculos", lab.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idDocente": %d, "tipoVinculo": "SOLICITACAO_TEMPORARIA"}
                                """.formatted(docente.getId())),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(post("/api/v1/laboratorios/{id}/vinculos", lab.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idDocente": %d, "tipoVinculo": "SOLICITACAO_TEMPORARIA"}
                                """.formatted(docente.getId())))
                .andExpect(status().isCreated());

        assertAdminOnly(() -> patch("/api/v1/laboratorios/{id}/vinculos/{idVinculo}/revogar", lab.getId(), vinculo.getId()),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(patch("/api/v1/laboratorios/{id}/vinculos/{idVinculo}/revogar", lab.getId(), vinculo.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // 8. Disciplinas: GET -> DOCENTE e ADMIN (ALUNO e TECNICO -> 403); POST/PATCH -> ADMIN
        assertAnonymous401AndInactive401(() -> get("/api/v1/disciplinas"), revogadoToken);
        mockMvc.perform(get("/api/v1/disciplinas").header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/disciplinas").header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/disciplinas").header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/disciplinas").header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        String createDiscJson = """
                {
                  "codigo": "RB-%s",
                  "nome": "Disciplina RBAC",
                  "periodoLetivo": "2026.2",
                  "idDocente": %d,
                  "idLaboratorio": %d
                }
                """.formatted(suffix, docente.getId(), lab.getId());
        assertAdminOnly(() -> post("/api/v1/disciplinas").contentType(MediaType.APPLICATION_JSON).content(createDiscJson),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        MvcResult createdDisc = mockMvc.perform(post("/api/v1/disciplinas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createDiscJson))
                .andExpect(status().isCreated())
                .andReturn();
        Long discId = objectMapper.readTree(createdDisc.getResponse().getContentAsString()).get("id").asLong();

        assertAdminOnly(() -> patch("/api/v1/disciplinas/{id}/encerrar", discId),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(patch("/api/v1/disciplinas/{id}/encerrar", discId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        // 9. GET /api/v1/auditoria -> apenas ADMINISTRADOR
        assertAdminOnly(() -> get("/api/v1/auditoria"), alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(get("/api/v1/auditoria").header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void enforceRbacMatrixAcrossAllPhase2Endpoints() throws Exception {
        String suffix = shortId();
        Usuario admin = criarUsuario("Rbac2Admin", PerfilAcesso.ADMINISTRADOR);
        Usuario docente = criarUsuario("Rbac2Docente", PerfilAcesso.DOCENTE);
        Usuario tecnico = criarUsuario("Rbac2Tecnico", PerfilAcesso.TECNICO);
        Usuario aluno = criarUsuario("Rbac2Aluno", PerfilAcesso.ALUNO);
        Usuario revogado = criarUsuario("Rbac2Revogado", PerfilAcesso.TECNICO);

        String adminToken = login(admin.getEmailInstitucional().valor());
        String docenteToken = login(docente.getEmailInstitucional().valor());
        String tecnicoToken = login(tecnico.getEmailInstitucional().valor());
        String alunoToken = login(aluno.getEmailInstitucional().valor());
        String revogadoToken = login(revogado.getEmailInstitucional().valor());

        revogado.inativar(Instant.now());
        usuarioRepository.salvar(revogado);

        Laboratorio lab1 = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab2 RBAC A " + suffix, "R2A-" + suffix, "101", "Redes", 20,
                StatusLaboratorio.ATIVO, null, Instant.now()));
        Laboratorio lab2 = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab2 RBAC B " + suffix, "R2B-" + suffix, "102", "Redes", 20,
                StatusLaboratorio.ATIVO, null, Instant.now()));

        // 1. POST/PUT /api/v1/equipamentos -> ADMINISTRADOR e TECNICO (DOCENTE, ALUNO -> 403; Anônimo/Revogado -> 401)
        String criarEqJson = """
                {
                  "idLaboratorio": %d,
                  "numeroPatrimonio": "PAT-R2-%s",
                  "categoria": "Switch",
                  "fabricanteModelo": "Cisco"
                }
                """.formatted(lab1.getId(), suffix);
        assertAnonymous401AndInactive401(
                () -> post("/api/v1/equipamentos").contentType(MediaType.APPLICATION_JSON).content(criarEqJson),
                revogadoToken);
        mockMvc.perform(post("/api/v1/equipamentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(criarEqJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/equipamentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(criarEqJson))
                .andExpect(status().isForbidden());

        MvcResult createdEq = mockMvc.perform(post("/api/v1/equipamentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(criarEqJson))
                .andExpect(status().isCreated())
                .andReturn();
        Long eqId = objectMapper.readTree(createdEq.getResponse().getContentAsString()).get("id").asLong();

        String updateEqJson = """
                {
                  "numeroPatrimonio": "PAT-R2-%s",
                  "categoria": "Switch L2",
                  "fabricanteModelo": "Cisco 2960"
                }
                """.formatted(suffix);
        assertAnonymous401AndInactive401(
                () -> put("/api/v1/equipamentos/{id}", eqId).contentType(MediaType.APPLICATION_JSON).content(updateEqJson),
                revogadoToken);
        mockMvc.perform(put("/api/v1/equipamentos/{id}", eqId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateEqJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/equipamentos/{id}", eqId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateEqJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(put("/api/v1/equipamentos/{id}", eqId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateEqJson))
                .andExpect(status().isOk());

        // 2. GET /api/v1/equipamentos & /{id} -> ADMINISTRADOR, TECNICO, DOCENTE (ALUNO -> 403)
        assertAnonymous401AndInactive401(() -> get("/api/v1/equipamentos"), revogadoToken);
        assertAnonymous401AndInactive401(() -> get("/api/v1/equipamentos/{id}", eqId), revogadoToken);
        mockMvc.perform(get("/api/v1/equipamentos").header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/equipamentos/{id}", eqId).header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        for (String token : List.of(docenteToken, tecnicoToken, adminToken)) {
            mockMvc.perform(get("/api/v1/equipamentos").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
            mockMvc.perform(get("/api/v1/equipamentos/{id}", eqId).header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
                    .andExpect(status().isOk());
        }

        // 3. /api/v1/movimentacoes -> ADMINISTRADOR, TECNICO, DOCENTE (ALUNO -> 403)
        String movJson = """
                {
                  "idEquipamento": %d,
                  "idLaboratorioDestino": %d,
                  "justificativa": "Teste RBAC movimentação"
                }
                """.formatted(eqId, lab2.getId());
        assertAnonymous401AndInactive401(() -> get("/api/v1/movimentacoes"), revogadoToken);
        assertAnonymous401AndInactive401(
                () -> post("/api/v1/movimentacoes").contentType(MediaType.APPLICATION_JSON).content(movJson),
                revogadoToken);
        mockMvc.perform(get("/api/v1/movimentacoes").header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/movimentacoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(movJson))
                .andExpect(status().isForbidden());

        MvcResult movRes = mockMvc.perform(post("/api/v1/movimentacoes")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(movJson))
                .andExpect(status().isCreated())
                .andReturn();
        Long movId = objectMapper.readTree(movRes.getResponse().getContentAsString()).get("idChamado").asLong();

        assertAnonymous401AndInactive401(
                () -> post("/api/v1/movimentacoes/{id}/confirmar-recebimento", movId), revogadoToken);
        assertAnonymous401AndInactive401(
                () -> post("/api/v1/movimentacoes/{id}/cancelar", movId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivoCancelamento\":\"Teste\"}"),
                revogadoToken);
        mockMvc.perform(post("/api/v1/movimentacoes/{id}/confirmar-recebimento", movId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/movimentacoes/{id}/cancelar", movId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivoCancelamento\":\"Teste\"}"))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/movimentacoes/{id}/confirmar-recebimento", movId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk());

        // 4. PATCH /api/v1/equipamentos/{id}/inativar -> apenas ADMINISTRADOR
        assertAdminOnly(() -> patch("/api/v1/equipamentos/{id}/inativar", eqId),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);

        // 5. /api/v1/checklists/** -> ADMINISTRADOR, TECNICO, DOCENTE (ALUNO -> 403)
        String checklistJson = """
                {
                  "idLaboratorio": %d,
                  "itens": [
                    {"idEquipamento": %d, "statusAvaliado": "COM_DEFEITO", "observacaoTecnica": "Porta queimada"}
                  ]
                }
                """.formatted(lab2.getId(), eqId);
        assertAnonymous401AndInactive401(
                () -> get("/api/v1/checklists/laboratorios/{labId}/itens-afericao", lab2.getId()), revogadoToken);
        assertAnonymous401AndInactive401(
                () -> post("/api/v1/checklists").contentType(MediaType.APPLICATION_JSON).content(checklistJson),
                revogadoToken);
        assertAnonymous401AndInactive401(() -> get("/api/v1/checklists"), revogadoToken);

        mockMvc.perform(get("/api/v1/checklists/laboratorios/{labId}/itens-afericao", lab2.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/checklists")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(checklistJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/checklists").header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());

        MvcResult chkRes = mockMvc.perform(post("/api/v1/checklists")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(checklistJson))
                .andExpect(status().isCreated())
                .andReturn();
        Long chkId = objectMapper.readTree(chkRes.getResponse().getContentAsString())
                .get("checklist").get("id").asLong();

        assertAnonymous401AndInactive401(
                () -> post("/api/v1/checklists/{id}/gerar-chamados", chkId), revogadoToken);
        assertAnonymous401AndInactive401(() -> get("/api/v1/checklists/{id}", chkId), revogadoToken);
        mockMvc.perform(post("/api/v1/checklists/{id}/gerar-chamados", chkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/checklists/{id}", chkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/v1/checklists/{id}/gerar-chamados", chkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isCreated());
        mockMvc.perform(get("/api/v1/checklists/{id}", chkId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        // Por fim, ADMIN consegue inativar eqId
        mockMvc.perform(patch("/api/v1/equipamentos/{id}/inativar", eqId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void enforceRbacMatrixAcrossAllPhase3Endpoints() throws Exception {
        String suffix = shortId();
        Usuario admin = criarUsuario("Rb3Admin", PerfilAcesso.ADMINISTRADOR);
        Usuario docente = criarUsuario("Rb3Docente", PerfilAcesso.DOCENTE);
        Usuario tecnico = criarUsuario("Rb3Tecnico", PerfilAcesso.TECNICO);
        Usuario aluno = criarUsuario("Rb3Aluno", PerfilAcesso.ALUNO);
        Usuario alunoOutro = criarUsuario("Rb3AluOut", PerfilAcesso.ALUNO);
        Usuario paraInativar = criarUsuario("Rb3Revog", PerfilAcesso.TECNICO);

        String adminToken = login(admin.getEmailInstitucional().valor());
        String docenteToken = login(docente.getEmailInstitucional().valor());
        String tecnicoToken = login(tecnico.getEmailInstitucional().valor());
        String alunoToken = login(aluno.getEmailInstitucional().valor());
        String alunoOutroToken = login(alunoOutro.getEmailInstitucional().valor());
        String revogadoToken = login(paraInativar.getEmailInstitucional().valor());

        paraInativar.inativar(Instant.now());
        usuarioRepository.salvar(paraInativar);

        Laboratorio lab = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Rbac3 " + suffix, "R3-" + suffix, "401", "Redes", 20,
                StatusLaboratorio.ATIVO, null, Instant.now()));

        // /api/v1/usuarios/tecnicos-ativos -> ADMIN e TECNICO apenas
        assertAnonymous401AndInactive401(() -> get("/api/v1/usuarios/tecnicos-ativos"), revogadoToken);
        mockMvc.perform(get("/api/v1/usuarios/tecnicos-ativos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/usuarios/tecnicos-ativos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/usuarios/tecnicos-ativos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/usuarios/tecnicos-ativos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        // /api/v1/chamados e opcoes -> 4 perfis autenticados (com isolamento por proprietário)
        assertAnonymous401AndInactive401(() -> get("/api/v1/chamados"), revogadoToken);
        assertAnonymous401AndInactive401(
                () -> get("/api/v1/chamados/laboratorios/{labId}/equipamentos-opcoes", lab.getId()), revogadoToken);
        assertAnonymous401AndInactive401(
                () -> post("/api/v1/chamados").contentType(MediaType.APPLICATION_JSON).content("{}"), revogadoToken);

        MvcResult chRes = mockMvc.perform(post("/api/v1/chamados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLabOrigem": %d,
                                  "idDocentePresente": %d,
                                  "categoriaProblema": "OUTROS",
                                  "descricaoJustificativa": "Chamado RBAC Fase 3."
                                }
                                """.formatted(lab.getId(), docente.getId())))
                .andExpect(status().isCreated())
                .andReturn();
        long chId = objectMapper.readTree(chRes.getResponse().getContentAsString()).get("id").asLong();

        assertAnonymous401AndInactive401(() -> get("/api/v1/chamados/{id}", chId), revogadoToken);
        mockMvc.perform(get("/api/v1/chamados/{id}", chId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoOutroToken))
                .andExpect(status().isForbidden());

        // Triagem, solicitar-informacao, comentarios -> apenas ADMIN e TECNICO
        String triarJson = """
                {
                  "categoriaProblema": "HARDWARE",
                  "prioridade": "MEDIA",
                  "idTecnicoAtribuido": %d
                }
                """.formatted(tecnico.getId());
        String msgJson = """
                {"mensagem": "Mensagem de teste RBAC."}
                """;

        assertAnonymous401AndInactive401(
                () -> patch("/api/v1/chamados/{id}/triar", chId)
                        .contentType(MediaType.APPLICATION_JSON).content(triarJson),
                revogadoToken);
        assertAnonymous401AndInactive401(
                () -> post("/api/v1/chamados/{id}/solicitar-informacao", chId)
                        .contentType(MediaType.APPLICATION_JSON).content(msgJson),
                revogadoToken);
        assertAnonymous401AndInactive401(
                () -> post("/api/v1/chamados/{id}/comentarios", chId)
                        .contentType(MediaType.APPLICATION_JSON).content(msgJson),
                revogadoToken);

        for (String forbiddenToken : List.of(alunoToken, docenteToken)) {
            mockMvc.perform(patch("/api/v1/chamados/{id}/triar", chId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON).content(triarJson))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/chamados/{id}/solicitar-informacao", chId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON).content(msgJson))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/chamados/{id}/comentarios", chId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON).content(msgJson))
                    .andExpect(status().isForbidden());
        }

        // Solicita info + resposta bloqueada a terceiros (outro aluno / docente / técnico não solicitante)
        mockMvc.perform(post("/api/v1/chamados/{id}/solicitar-informacao", chId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON).content(msgJson))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/chamados/{id}/responder-informacao", chId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoOutroToken)
                        .contentType(MediaType.APPLICATION_JSON).content(msgJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/chamados/{id}/responder-informacao", chId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken)
                        .contentType(MediaType.APPLICATION_JSON).content(msgJson))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/v1/chamados/{id}/responder-informacao", chId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken)
                        .contentType(MediaType.APPLICATION_JSON).content(msgJson))
                .andExpect(status().isOk());

        // Cancelamento proibido para outro aluno -> 403
        mockMvc.perform(post("/api/v1/chamados/{id}/cancelar", chId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoOutroToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivoCancelamento": "Terceiro"}
                                """))
                .andExpect(status().isForbidden());

        // Triar para viabilizar OS
        mockMvc.perform(patch("/api/v1/chamados/{id}/triar", chId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON).content(triarJson))
                .andExpect(status().isOk());

        // /api/v1/ordens-servico/** -> ADMIN e TECNICO apenas (DOCENTE e ALUNO -> 403)
        assertAnonymous401AndInactive401(() -> get("/api/v1/ordens-servico"), revogadoToken);
        assertAnonymous401AndInactive401(
                () -> post("/api/v1/ordens-servico").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idChamado": %d}
                                """.formatted(chId)),
                revogadoToken);
        for (String forbiddenToken : List.of(alunoToken, docenteToken)) {
            mockMvc.perform(get("/api/v1/ordens-servico")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/ordens-servico")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"idChamado": %d}
                                    """.formatted(chId)))
                    .andExpect(status().isForbidden());
        }

        MvcResult osRes = mockMvc.perform(post("/api/v1/ordens-servico")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idChamado": %d}
                                """.formatted(chId)))
                .andExpect(status().isCreated())
                .andReturn();
        long osId = objectMapper.readTree(osRes.getResponse().getContentAsString()).get("id").asLong();

        assertAnonymous401AndInactive401(() -> get("/api/v1/ordens-servico/{id}", osId), revogadoToken);
        for (String forbiddenToken : List.of(alunoToken, docenteToken)) {
            mockMvc.perform(get("/api/v1/ordens-servico/{id}", osId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(patch("/api/v1/ordens-servico/{id}/diagnostico", osId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"diagnosticoTecnico": "Teste"}
                                    """))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/ordens-servico/{id}/pausar", osId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"motivo": "Teste"}
                                    """))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/ordens-servico/{id}/retomar", osId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/ordens-servico/{id}/baixas-peca", osId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"descricaoPeca": "Cabo", "quantidade": 1}
                                    """))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/ordens-servico/{id}/encerrar", osId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken))
                    .andExpect(status().isForbidden());
        }

        // /api/v1/pecas-estoque/** -> ADMIN/TECNICO para consulta/edição/entrada; ADMIN exclusivo para inativar
        String pecaJson = """
                {
                  "codigoSku": "RB3-%s",
                  "nomeDescricao": "Fonte Teste RBAC",
                  "categoria": "Fontes",
                  "quantidadeDisponivel": 4,
                  "estoqueMinimo": 1
                }
                """.formatted(suffix.toUpperCase());
        assertAnonymous401AndInactive401(() -> get("/api/v1/pecas-estoque"), revogadoToken);
        assertAnonymous401AndInactive401(
                () -> post("/api/v1/pecas-estoque").contentType(MediaType.APPLICATION_JSON).content(pecaJson),
                revogadoToken);
        for (String forbiddenToken : List.of(alunoToken, docenteToken)) {
            mockMvc.perform(get("/api/v1/pecas-estoque")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/pecas-estoque")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbiddenToken)
                            .contentType(MediaType.APPLICATION_JSON).content(pecaJson))
                    .andExpect(status().isForbidden());
        }

        MvcResult pecaRes = mockMvc.perform(post("/api/v1/pecas-estoque")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON).content(pecaJson))
                .andExpect(status().isCreated())
                .andReturn();
        long pecaId = objectMapper.readTree(pecaRes.getResponse().getContentAsString()).get("id").asLong();

        assertAdminOnly(
                () -> patch("/api/v1/pecas-estoque/{id}/inativar", pecaId),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(patch("/api/v1/pecas-estoque/{id}/inativar", pecaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    @Test
    void enforceRbacMatrixAcrossAllPhase4Endpoints() throws Exception {
        String suffix = shortId();
        Usuario admin = criarUsuario("Rb4Admin", PerfilAcesso.ADMINISTRADOR);
        Usuario docente = criarUsuario("Rb4Docente", PerfilAcesso.DOCENTE);
        Usuario docenteOutro = criarUsuario("Rb4DocOut", PerfilAcesso.DOCENTE);
        Usuario tecnico = criarUsuario("Rb4Tecnico", PerfilAcesso.TECNICO);
        Usuario aluno = criarUsuario("Rb4Aluno", PerfilAcesso.ALUNO);
        Usuario paraInativar = criarUsuario("Rb4Revog", PerfilAcesso.DOCENTE);

        String adminToken = login(admin.getEmailInstitucional().valor());
        String docenteToken = login(docente.getEmailInstitucional().valor());
        String docenteOutroToken = login(docenteOutro.getEmailInstitucional().valor());
        String tecnicoToken = login(tecnico.getEmailInstitucional().valor());
        String alunoToken = login(aluno.getEmailInstitucional().valor());
        String revogadoToken = login(paraInativar.getEmailInstitucional().valor());

        paraInativar.inativar(Instant.now());
        usuarioRepository.salvar(paraInativar);

        Laboratorio lab = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Rbac4 " + suffix, "R4-" + suffix, "501", "Telemática", 25,
                StatusLaboratorio.ATIVO, null, Instant.now()));

        // 1. /api/v1/public/laboratorios/** -> GET público sem JWT; escrita bloqueada
        mockMvc.perform(get("/api/v1/public/laboratorios")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/public/laboratorios/filtros")).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/public/laboratorios/{id}", lab.getId())).andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/public/laboratorios/{id}", lab.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/v1/public/laboratorios")).andExpect(status().isUnauthorized());

        // 2. /api/v1/dashboard/** -> exclusivo ADMINISTRADOR
        assertAdminOnly(() -> get("/api/v1/dashboard/metricas"), alunoToken, docenteToken, tecnicoToken, revogadoToken);
        assertAdminOnly(() -> get("/api/v1/dashboard/filtros"), alunoToken, docenteToken, tecnicoToken, revogadoToken);
        mockMvc.perform(get("/api/v1/dashboard/metricas")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/dashboard/filtros")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());

        // 3. /api/v1/solicitacoes-acesso/**
        LocalDate hoje = LocalDate.now();
        String solJson = """
                {
                  "idLaboratorio": %d,
                  "periodoAcessoInicio": "%s",
                  "periodoAcessoFim": "%s",
                  "justificativa": "Solicitação de acesso RBAC Fase 4."
                }
                """.formatted(lab.getId(), hoje, hoje.plusDays(7));

        assertAnonymous401AndInactive401(() -> get("/api/v1/solicitacoes-acesso"), revogadoToken);
        assertAnonymous401AndInactive401(
                () -> post("/api/v1/solicitacoes-acesso").contentType(MediaType.APPLICATION_JSON).content(solJson),
                revogadoToken);

        for (String forbidden : List.of(alunoToken, tecnicoToken)) {
            mockMvc.perform(get("/api/v1/solicitacoes-acesso")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbidden))
                    .andExpect(status().isForbidden());
            mockMvc.perform(post("/api/v1/solicitacoes-acesso")
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbidden)
                            .contentType(MediaType.APPLICATION_JSON).content(solJson))
                    .andExpect(status().isForbidden());
        }
        // ADMIN não abre solicitação docente (POST /) -> 403
        mockMvc.perform(post("/api/v1/solicitacoes-acesso")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON).content(solJson))
                .andExpect(status().isForbidden());

        MvcResult solRes = mockMvc.perform(post("/api/v1/solicitacoes-acesso")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken)
                        .contentType(MediaType.APPLICATION_JSON).content(solJson))
                .andExpect(status().isCreated())
                .andReturn();
        long solId = objectMapper.readTree(solRes.getResponse().getContentAsString()).get("id").asLong();

        assertAnonymous401AndInactive401(() -> get("/api/v1/solicitacoes-acesso/{id}", solId), revogadoToken);
        for (String forbidden : List.of(alunoToken, tecnicoToken, docenteOutroToken)) {
            mockMvc.perform(get("/api/v1/solicitacoes-acesso/{id}", solId)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + forbidden))
                    .andExpect(status().isForbidden());
        }

        assertAdminOnly(
                () -> post("/api/v1/solicitacoes-acesso/{id}/aprovar", solId),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);
        assertAdminOnly(
                () -> post("/api/v1/solicitacoes-acesso/{id}/indeferir", solId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivo": "Teste RBAC"}
                                """),
                alunoToken, docenteToken, tecnicoToken, revogadoToken);

        mockMvc.perform(post("/api/v1/solicitacoes-acesso/{id}/aprovar", solId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk());
    }

    private void assertAnonymous401AndInactive401(
            Supplier<? extends AbstractMockHttpServletRequestBuilder<?>> requestFactory,
            String revogadoToken) throws Exception {
        mockMvc.perform(requestFactory.get()).andExpect(status().isUnauthorized());
        mockMvc.perform(requestFactory.get().header(HttpHeaders.AUTHORIZATION, "Bearer " + revogadoToken))
                .andExpect(status().isUnauthorized());
    }

    private void assertAdminOnly(
            Supplier<? extends AbstractMockHttpServletRequestBuilder<?>> requestFactory,
            String alunoToken,
            String docenteToken,
            String tecnicoToken,
            String revogadoToken) throws Exception {
        mockMvc.perform(requestFactory.get()).andExpect(status().isUnauthorized());
        mockMvc.perform(requestFactory.get().header(HttpHeaders.AUTHORIZATION, "Bearer " + revogadoToken))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(requestFactory.get().header(HttpHeaders.AUTHORIZATION, "Bearer " + alunoToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(requestFactory.get().header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(requestFactory.get().header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isForbidden());
    }

    private Usuario criarUsuario(String prefix, PerfilAcesso perfil) {
        String id = shortId();
        return usuarioRepository.salvar(Usuario.criar(
                new NomeCompleto(prefix + " " + id),
                new MatriculaSiape("RB" + id),
                EmailInstitucional.of("rbac." + id + "@ifce.edu.br", List.of("ifce.edu.br")),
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
