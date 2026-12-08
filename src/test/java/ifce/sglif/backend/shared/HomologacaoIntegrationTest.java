package ifce.sglif.backend.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
import ifce.sglif.backend.shared.infrastructure.homolog.HomologCookieFilter;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class HomologacaoIntegrationTest {

    private static final String VALID_TOKEN = "SGLIF-HOMOLOG-TEST-TOKEN";

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private HomologCookieFilter homologCookieFilter;

    @Autowired
    private ObjectMapper objectMapper;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .addFilters(homologCookieFilter)
                .apply(springSecurity())
                .build();
    }

    @Test
    void deveValidarTokenGravarCookieEIsolarCompletamenteDadosDeHomologacao() throws Exception {
        // 1. Token inválido -> 401
        mockMvc.perform(post("/api/v1/homolog/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token": "TOKEN-ERRADO"}
                                """))
                .andExpect(status().isUnauthorized());

        // 2. Token válido -> 200 + Set-Cookie sglif_homolog_token
        MvcResult validateRes = mockMvc.perform(post("/api/v1/homolog/validar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"token": "%s"}
                                """.formatted(VALID_TOKEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.habilitado").value(true))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.credenciaisDemo").isArray())
                .andReturn();

        String setCookie = validateRes.getResponse().getHeader(HttpHeaders.SET_COOKIE);
        assertThat(setCookie).contains("sglif_homolog_token=" + VALID_TOKEN);

        Cookie homologCookie = new Cookie("sglif_homolog_token", VALID_TOKEN);

        // 3. Sem cookie (schema public): admin.homolog@ifce.edu.br NÃO existe
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "admin.homolog@ifce.edu.br", "senha": "Homolog@2026"}
                                """))
                .andExpect(status().isUnauthorized());

        // 4. Com cookie (schema homolog): login funciona e dashboard/portal retornam dados fictícios
        MvcResult loginHomolog = mockMvc.perform(post("/api/v1/auth/login")
                        .cookie(homologCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "admin.homolog@ifce.edu.br", "senha": "Homolog@2026"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andReturn();

        String homologJwt = objectMapper.readTree(loginHomolog.getResponse().getContentAsString())
                .get("accessToken")
                .asString();

        mockMvc.perform(get("/api/v1/dashboard/metricas")
                        .cookie(homologCookie)
                        .param("periodo", "TODOS")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + homologJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.semDados").value(false))
                .andExpect(jsonPath("$.totalChamados").isNumber());

        // 5. JWT emitido em homolog NÃO pode ser usado sem o cookie (em public) -> 401
        mockMvc.perform(get("/api/v1/dashboard/metricas")
                        .param("periodo", "TODOS")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + homologJwt))
                .andExpect(status().isUnauthorized());

        // 6. Primeiro Acesso em homolog retorna codigoPreviewHomolog para validação
        mockMvc.perform(post("/api/v1/auth/primeiro-acesso/solicitar")
                        .cookie(homologCookie)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailInstitucional": "primeiro.acesso@ifce.edu.br", "matriculaSiape": "2026999"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigoPreviewHomolog").isNotEmpty());

        // 7. Sair da homologação expira o cookie
        MvcResult sairRes = mockMvc.perform(post("/api/v1/homolog/sair").cookie(homologCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false))
                .andReturn();
        assertThat(sairRes.getResponse().getHeader(HttpHeaders.SET_COOKIE)).contains("Max-Age=0");
    }
}
