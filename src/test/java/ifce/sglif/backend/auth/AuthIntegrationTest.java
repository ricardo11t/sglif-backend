package ifce.sglif.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
import ifce.sglif.backend.usuarios.domain.EmailInstitucional;
import ifce.sglif.backend.usuarios.domain.MatriculaSiape;
import ifce.sglif.backend.usuarios.domain.NomeCompleto;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import jakarta.servlet.http.Cookie;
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
class AuthIntegrationTest {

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
    void loginPorEmailEMatriculaRetornaJwtECookieHttpOnlyERejeitaCredenciaisInvalidas() throws Exception {
        Usuario user = criarUsuario("Auth Docente", "DOCENTE", true, "Senha@1234");

        // Login por e-mail
        MvcResult loginEmail = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "Senha@1234"}
                                """.formatted(user.getEmailInstitucional().valor())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.expiresIn").value(900))
                .andExpect(jsonPath("$.usuario.emailInstitucional").value(user.getEmailInstitucional().valor()))
                .andReturn();

        String setCookie = loginEmail.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains("sglif_refresh_token=");
        assertThat(setCookie).contains("HttpOnly");
        assertThat(setCookie).contains("SameSite=Strict");
        assertThat(setCookie).contains("Path=/api/v1/auth");

        // Login por matrícula
        MvcResult loginMatricula = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "Senha@1234"}
                                """.formatted(user.getMatriculaSiape().valor())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String accessToken = extractAccessToken(loginMatricula);
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(user.getId()))
                .andExpect(jsonPath("$.perfilAcesso").value("DOCENTE"));

        // UC00-E1: senha errada
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "Errada@999"}
                                """.formatted(user.getEmailInstitucional().valor())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Usuário ou senha inválidos"));
    }

    @Test
    void usuarioInativoRecebe403NoLogin() throws Exception {
        Usuario inativo = criarUsuario("Auth Inativo", "ALUNO", false, "Senha@1234");

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "Senha@1234"}
                                """.formatted(inativo.getEmailInstitucional().valor())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("USER_INACTIVE"))
                .andExpect(jsonPath("$.detail").value("Sua conta encontra-se inativa. Procure a administração."));
    }

    @Test
    void rotacaoDeRefreshTokenELogoutAuditado() throws Exception {
        Usuario user = criarUsuario("Auth Refresh", "TECNICO", true, "Senha@1234");

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "Senha@1234"}
                                """.formatted(user.getEmailInstitucional().valor())))
                .andExpect(status().isOk())
                .andReturn();

        String refresh1 = extractRefreshCookieValue(loginResult);
        assertThat(refresh1).isNotBlank();

        MvcResult refreshResult = mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("sglif_refresh_token", refresh1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String access2 = extractAccessToken(refreshResult);
        String refresh2 = extractRefreshCookieValue(refreshResult);
        assertThat(refresh2).isNotBlank().isNotEqualTo(refresh1);

        // Reuso do refresh token antigo deve ser bloqueado (401)
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("sglif_refresh_token", refresh1)))
                .andExpect(status().isUnauthorized());

        // Logout revoga refresh token atual e registra LOGOUT na auditoria
        MvcResult logoutResult = mockMvc.perform(post("/api/v1/auth/logout")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + access2)
                        .cookie(new Cookie("sglif_refresh_token", refresh2)))
                .andExpect(status().isNoContent())
                .andReturn();

        assertThat(logoutResult.getResponse().getHeader(HttpHeaders.SET_COOKIE)).contains("Max-Age=0");

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("sglif_refresh_token", refresh2)))
                .andExpect(status().isUnauthorized());

        List<String> acoes = jdbcTemplate.queryForList("""
                SELECT acao_realizada
                FROM log_auditoria
                WHERE id_usuario = ?
                ORDER BY id_log ASC
                """, String.class, user.getId());
        assertThat(acoes).contains("LOGIN", "LOGOUT");
    }

    @Test
    void inativarUsuarioEncerraSessaoJwtERefreshImediatamenteDe04() throws Exception {
        Usuario admin = criarUsuario("Auth Admin", "ADMINISTRADOR", true, "Admin@1234");
        Usuario alvo = criarUsuario("Auth Alvo", "DOCENTE", true, "Senha@1234");

        String adminToken = loginAndGetAccessToken(admin.getEmailInstitucional().valor(), "Admin@1234");
        MvcResult alvoLogin = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "Senha@1234"}
                                """.formatted(alvo.getEmailInstitucional().valor())))
                .andExpect(status().isOk())
                .andReturn();

        String alvoToken = extractAccessToken(alvoLogin);
        String alvoRefresh = extractRefreshCookieValue(alvoLogin);

        // Token funciona antes da inativação
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alvoToken))
                .andExpect(status().isOk());

        // Admin inativa usuário alvo
        mockMvc.perform(patch("/api/v1/usuarios/{id}/status", alvo.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"statusConta": "INATIVO"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusConta").value("INATIVO"));

        // Access token ainda não expirado deve ser rejeitado imediatamente (DE-04)
        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + alvoToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("SESSION_REVOKED"));

        // Refresh token também revogado
        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("sglif_refresh_token", alvoRefresh)))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void alterarSenhaIncrementaTokenVersionEInvalidaSessoesAnteriores() throws Exception {
        Usuario user = criarUsuario("Auth Senha", "ALUNO", true, "Senha@1234");

        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "Senha@1234"}
                                """.formatted(user.getEmailInstitucional().valor())))
                .andExpect(status().isOk())
                .andReturn();

        String oldToken = extractAccessToken(loginResult);
        String oldRefresh = extractRefreshCookieValue(loginResult);

        mockMvc.perform(post("/api/v1/auth/alterar-senha")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + oldToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senhaAtual": "Errada@000", "novaSenha": "NovaSenha@123"}
                                """))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(post("/api/v1/auth/alterar-senha")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + oldToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"senhaAtual": "Senha@1234", "novaSenha": "NovaSenha@123"}
                                """))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/auth/me")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + oldToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("SESSION_REVOKED"));

        mockMvc.perform(post("/api/v1/auth/refresh")
                        .cookie(new Cookie("sglif_refresh_token", oldRefresh)))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "NovaSenha@123"}
                                """.formatted(user.getEmailInstitucional().valor())))
                .andExpect(status().isOk());
    }

    private Usuario criarUsuario(String nome, String perfil, boolean ativo, String rawPassword) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        Instant now = Instant.now();
        Usuario usuario = Usuario.criar(
                new NomeCompleto(nome + " " + suffix),
                new MatriculaSiape("AT" + suffix),
                EmailInstitucional.of("auth." + suffix + "@ifce.edu.br", List.of("ifce.edu.br")),
                passwordEncoder.encode(rawPassword),
                PerfilAcesso.valueOf(perfil),
                now);
        if (!ativo) {
            usuario.inativar(now);
        }
        return usuarioRepository.salvar(usuario);
    }

    private String loginAndGetAccessToken(String login, String senha) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "%s"}
                                """.formatted(login, senha)))
                .andExpect(status().isOk())
                .andReturn();
        return extractAccessToken(result);
    }

    private String extractAccessToken(MvcResult result) throws Exception {
        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("accessToken").asString();
    }

    private String extractRefreshCookieValue(MvcResult result) {
        Cookie cookie = result.getResponse().getCookie("sglif_refresh_token");
        if (cookie != null) {
            return cookie.getValue();
        }
        String header = result.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        if (header == null) {
            return null;
        }
        for (String part : header.split(";")) {
            String trimmed = part.trim();
            if (trimmed.startsWith("sglif_refresh_token=")) {
                return trimmed.substring("sglif_refresh_token=".length());
            }
        }
        return null;
    }
}
