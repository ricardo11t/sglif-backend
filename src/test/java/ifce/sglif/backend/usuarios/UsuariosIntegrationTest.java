package ifce.sglif.backend.usuarios;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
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
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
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
class UsuariosIntegrationTest {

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
    void crudManualValidacoesDuplicidadeAutoInativacaoEDocentesAtivos() throws Exception {
        Usuario admin = criarAdmin("UsrAdmin");
        String adminToken = login(admin.getEmailInstitucional().valor(), "Admin@1234");
        String suffix = shortId();

        // Criar docente
        MvcResult createResult = mockMvc.perform(post("/api/v1/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeCompleto": "Prof. Helena Costa",
                                  "matriculaSiape": "DOC%s",
                                  "emailInstitucional": "helena.%s@ifce.edu.br",
                                  "perfilAcesso": "DOCENTE",
                                  "senha": "Docente@123"
                                }
                                """.formatted(suffix, suffix)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusConta").value("ATIVO"))
                .andReturn();

        Long docenteId = objectMapper.readTree(createResult.getResponse().getContentAsString()).get("id").asLong();

        // UC01-E1: duplicidade de e-mail case-insensitive
        mockMvc.perform(post("/api/v1/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeCompleto": "Outra Helena",
                                  "matriculaSiape": "OUT%s",
                                  "emailInstitucional": "HELENA.%s@IFCE.EDU.BR",
                                  "perfilAcesso": "DOCENTE",
                                  "senha": "Docente@123"
                                }
                                """.formatted(suffix, suffix)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "Dados duplicados: Já existe um usuário cadastrado com este e-mail/matrícula"));

        // Domínio inválido
        mockMvc.perform(post("/api/v1/usuarios")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeCompleto": "Externo Gmail",
                                  "matriculaSiape": "EXT%s",
                                  "emailInstitucional": "externo.%s@gmail.com",
                                  "perfilAcesso": "ALUNO",
                                  "senha": "Aluno@1234"
                                }
                                """.formatted(suffix, suffix)))
                .andExpect(status().isUnprocessableContent());

        // Buscar por ID e atualizar
        mockMvc.perform(get("/api/v1/usuarios/{id}", docenteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeCompleto").value("Prof. Helena Costa"));

        mockMvc.perform(put("/api/v1/usuarios/{id}", docenteId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeCompleto": "Prof. Helena Costa Atualizada",
                                  "matriculaSiape": "DOC%s",
                                  "emailInstitucional": "helena.%s@ifce.edu.br",
                                  "perfilAcesso": "DOCENTE"
                                }
                                """.formatted(suffix, suffix)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nomeCompleto").value("Prof. Helena Costa Atualizada"));

        // Docentes ativos lista Helena
        mockMvc.perform(get("/api/v1/usuarios/docentes-ativos")
                        .param("busca", "Helena Costa Atualizada")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(docenteId));

        // Auto-inativação bloqueada (422)
        mockMvc.perform(patch("/api/v1/usuarios/{id}/status", admin.getId())
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"statusConta": "INATIVO"}
                                """))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("SELF_INACTIVATION_FORBIDDEN"));

        // Listagem paginada
        mockMvc.perform(get("/api/v1/usuarios")
                        .param("busca", suffix)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(docenteId));
    }

    @Test
    void importacaoCsvEXlsxComRollbackAtomicoEImportacaoValida() throws Exception {
        Usuario admin = criarAdmin("UsrImportAdmin");
        String adminToken = login(admin.getEmailInstitucional().valor(), "Admin@1234");
        String suffix = shortId();

        // UC01-E2: CSV com 1 linha válida + 1 inválida -> rollback 100% atômico (0 inseridos)
        String invalidCsv = "nome_completo,matricula_siape,email_institucional,perfil_acesso,senha\n"
                + "Aluno Valido Rollback,RBK1" + suffix + ",rbk1." + suffix + "@aluno.ifce.edu.br,ALUNO,Senha@123\n"
                + "Admin Indevido,RBK2" + suffix + ",rbk2." + suffix + "@gmail.com,ADMINISTRADOR,123\n";

        MockMultipartFile invalidCsvFile = new MockMultipartFile(
                "file",
                "usuarios_erro.csv",
                "text/csv",
                invalidCsv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/v1/usuarios/importacao")
                        .file(invalidCsvFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("IMPORT_VALIDATION_FAILED"))
                .andExpect(jsonPath("$.erros.length()").value(org.hamcrest.Matchers.greaterThanOrEqualTo(2)));

        // Garante zero inserção parcial
        assertThat(usuarioRepository.existePorEmail("rbk1." + suffix + "@aluno.ifce.edu.br")).isFalse();

        // CSV válido
        String validCsv = "nome_completo,matricula_siape,email_institucional,perfil_acesso,senha\n"
                + "Aluno Importado CSV,CSV1" + suffix + ",csv1." + suffix + "@aluno.ifce.edu.br,ALUNO,Senha@123\n"
                + "Docente Importado CSV,CSV2" + suffix + ",csv2." + suffix + "@ifce.edu.br,DOCENTE,\n";

        MockMultipartFile validCsvFile = new MockMultipartFile(
                "file",
                "usuarios_ok.csv",
                "text/csv",
                validCsv.getBytes(StandardCharsets.UTF_8));

        mockMvc.perform(multipart("/api/v1/usuarios/importacao")
                        .file(validCsvFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalImportados").value(2))
                .andExpect(jsonPath("$.usuarios.length()").value(2));

        assertThat(usuarioRepository.existePorEmail("csv1." + suffix + "@aluno.ifce.edu.br")).isTrue();
        assertThat(usuarioRepository.existePorEmail("csv2." + suffix + "@ifce.edu.br")).isTrue();

        // XLSX válido via XSSFWorkbook
        byte[] xlsxBytes = buildXlsx(
                new String[]{"Tecnico XLSX " + suffix, "XLSX1" + suffix, "xlsx1." + suffix + "@ifce.edu.br", "TECNICO", "Tecnico@123"});

        MockMultipartFile validXlsxFile = new MockMultipartFile(
                "file",
                "usuarios_ok.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                xlsxBytes);

        mockMvc.perform(multipart("/api/v1/usuarios/importacao")
                        .file(validXlsxFile)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalImportados").value(1));

        assertThat(usuarioRepository.existePorEmail("xlsx1." + suffix + "@ifce.edu.br")).isTrue();

        // Auditoria IMPORT_BATCH registrada
        Integer batchAudits = jdbcTemplate.queryForObject("""
                SELECT COUNT(*) FROM log_auditoria
                WHERE id_usuario = ? AND acao_realizada = 'IMPORT_BATCH'
                """, Integer.class, admin.getId());
        assertThat(batchAudits).isEqualTo(2);
    }

    private byte[] buildXlsx(String[]... rows) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Usuarios");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("nome_completo");
            header.createCell(1).setCellValue("matricula_siape");
            header.createCell(2).setCellValue("email_institucional");
            header.createCell(3).setCellValue("perfil_acesso");
            header.createCell(4).setCellValue("senha");
            for (int i = 0; i < rows.length; i++) {
                Row row = sheet.createRow(i + 1);
                for (int c = 0; c < rows[i].length; c++) {
                    row.createCell(c).setCellValue(rows[i][c]);
                }
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }

    private Usuario criarAdmin(String prefix) {
        String id = shortId();
        Instant now = Instant.now();
        return usuarioRepository.salvar(Usuario.criar(
                new NomeCompleto(prefix + " " + id),
                new MatriculaSiape("UA" + id),
                EmailInstitucional.of("uadmin." + id + "@ifce.edu.br", List.of("ifce.edu.br")),
                passwordEncoder.encode("Admin@1234"),
                PerfilAcesso.ADMINISTRADOR,
                now));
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
