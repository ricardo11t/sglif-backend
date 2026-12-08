package ifce.sglif.backend.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
import ifce.sglif.backend.shared.application.EmailSenderPort;
import ifce.sglif.backend.usuarios.domain.EmailInstitucional;
import ifce.sglif.backend.usuarios.domain.MatriculaSiape;
import ifce.sglif.backend.usuarios.domain.NomeCompleto;
import ifce.sglif.backend.usuarios.domain.PerfilAcesso;
import ifce.sglif.backend.usuarios.domain.Usuario;
import ifce.sglif.backend.usuarios.domain.UsuarioRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Import({TestcontainersConfiguration.class, PrimeiroAcessoIntegrationTest.CapturingEmailConfig.class})
@ActiveProfiles("test")
class PrimeiroAcessoIntegrationTest {

    static final AtomicReference<String> LAST_CODE = new AtomicReference<>();

    @TestConfiguration
    static class CapturingEmailConfig {
        @Bean
        @Primary
        EmailSenderPort capturingEmailSenderPort() {
            return (email, nome, codigo, validadeMinutos) -> LAST_CODE.set(codigo);
        }
    }

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        LAST_CODE.set(null);
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void deveCompletarFluxoDePrimeiroAcessoAtivandoContaComNovaSenha() throws Exception {
        String id = UUID.randomUUID().toString().replace("-", "").substring(0, 8);
        String email = "primeiro." + id + "@ifce.edu.br";
        String matricula = "PA" + id;

        Usuario usuario = Usuario.criar(
                new NomeCompleto("Docente Pendente " + id),
                new MatriculaSiape(matricula),
                EmailInstitucional.of(email, List.of("ifce.edu.br")),
                passwordEncoder.encode("Temporaria@123"),
                PerfilAcesso.DOCENTE,
                Instant.now());
        usuario.inativar(Instant.now());
        usuarioRepository.salvar(usuario);

        // 1. Solicitar código
        mockMvc.perform(post("/api/v1/auth/primeiro-acesso/solicitar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailInstitucional": "%s", "matriculaSiape": "%s"}
                                """.formatted(email, matricula)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.validadeMinutos").value(15))
                .andExpect(jsonPath("$.codigoPreviewHomolog").isEmpty());

        String codigo = LAST_CODE.get();
        assertThat(codigo).matches("\\d{6}");

        // 2. Código incorreto -> 422
        mockMvc.perform(post("/api/v1/auth/primeiro-acesso/validar-codigo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailInstitucional": "%s", "matriculaSiape": "%s", "codigo": "000000"}
                                """.formatted(email, matricula)))
                .andExpect(status().isUnprocessableEntity());

        // 3. Código correto -> 200
        mockMvc.perform(post("/api/v1/auth/primeiro-acesso/validar-codigo")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailInstitucional": "%s", "matriculaSiape": "%s", "codigo": "%s"}
                                """.formatted(email, matricula, codigo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true));

        // 4. Ativar conta definindo nova senha -> 200
        mockMvc.perform(post("/api/v1/auth/primeiro-acesso/ativar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailInstitucional": "%s", "matriculaSiape": "%s", "codigo": "%s", "novaSenha": "NovaSenha@2026"}
                                """.formatted(email, matricula, codigo)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativada").value(true));

        // 5. Login com a nova senha funciona
        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"login": "%s", "senha": "NovaSenha@2026"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        // 6. Conta já ativa não pode refazer primeiro acesso
        mockMvc.perform(post("/api/v1/auth/primeiro-acesso/solicitar")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"emailInstitucional": "%s", "matriculaSiape": "%s"}
                                """.formatted(email, matricula)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("FIRST_ACCESS_ALREADY_ACTIVE"));
    }
}
