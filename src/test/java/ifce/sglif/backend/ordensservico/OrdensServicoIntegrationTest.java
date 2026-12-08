package ifce.sglif.backend.ordensservico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import ifce.sglif.backend.ordensservico.domain.OrdemServico;
import ifce.sglif.backend.shared.application.OrdemServicoAguardandoPecaEvent;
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
class OrdensServicoIntegrationTest {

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
    void cicloCompletoOrdemServicoMttrPecasSoftDeleteECascataUc08() throws Exception {
        String suffix = shortId();
        Usuario admin = criarUsuario("AdminOs", PerfilAcesso.ADMINISTRADOR);
        Usuario tecnico = criarUsuario("TecOs", PerfilAcesso.TECNICO);
        Usuario docente = criarUsuario("DocOs", PerfilAcesso.DOCENTE);

        String adminToken = login(admin.getEmailInstitucional().valor());
        String tecnicoToken = login(tecnico.getEmailInstitucional().valor());
        String docenteToken = login(docente.getEmailInstitucional().valor());

        Laboratorio lab = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Manutenção " + suffix, "LM-" + suffix, "305", "Eletrônica", 20,
                StatusLaboratorio.ATIVO, null, Instant.now()));

        Long eq1 = criarEquipamento(tecnicoToken, lab.getId(), "PAT-OS1-" + suffix);
        Long eq2 = criarEquipamento(tecnicoToken, lab.getId(), "PAT-OS2-" + suffix);

        // Abre chamado 1 e chamado não-triado
        long chamadoTriadoId = abrirChamado(docenteToken, lab.getId(), eq1, "HARDWARE", "Osciloscópio não liga.");
        long chamadoAbertoId = abrirChamado(docenteToken, lab.getId(), eq2, "REDE_INTERNET", "Porta Ethernet sem link.");

        // 1. Não permite abrir OS antes da triagem (ABERTO)
        mockMvc.perform(post("/api/v1/ordens-servico")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idChamado": %d}
                                """.formatted(chamadoAbertoId)))
                .andExpect(status().isUnprocessableContent());

        // Triar chamado 1
        mockMvc.perform(patch("/api/v1/chamados/{id}/triar", chamadoTriadoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "categoriaProblema": "HARDWARE",
                                  "prioridade": "ALTA",
                                  "idTecnicoAtribuido": %d
                                }
                                """.formatted(tecnico.getId())))
                .andExpect(status().isOk());

        // 2. Abre OS 1:1 -> equipamento muda para EM_MANUTENCAO
        MvcResult osRes = mockMvc.perform(post("/api/v1/ordens-servico")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idChamado": %d}
                                """.formatted(chamadoTriadoId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusReparo").value("EM_REPARO"))
                .andExpect(jsonPath("$.equipamentoStatusOperacional").value("EM_MANUTENCAO"))
                .andReturn();
        long osId = objectMapper.readTree(osRes.getResponse().getContentAsString()).get("id").asLong();

        // Segunda OS para o mesmo chamado -> 409 Conflict
        mockMvc.perform(post("/api/v1/ordens-servico")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idChamado": %d}
                                """.formatted(chamadoTriadoId)))
                .andExpect(status().isConflict());

        // 3. UC08-E1: pausa por falta de peça -> AGUARDANDO_PECA + ordem_servico_pausa aberta + evento
        mockMvc.perform(post("/api/v1/ordens-servico/{id}/pausar", osId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivo": "Aguardando fusível 250V 5A."}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusReparo").value("AGUARDANDO_PECA"))
                .andExpect(jsonPath("$.pausaIniciadaEm").isNotEmpty())
                .andExpect(jsonPath("$.pausas.length()").value(1))
                .andExpect(jsonPath("$.pausas[0].fimPausa").isEmpty());

        assertThat(applicationEvents.stream(OrdemServicoAguardandoPecaEvent.class)
                .anyMatch(ev -> ev.idOs().equals(osId)))
                .isTrue();

        // Tentativa de encerrar enquanto AGUARDANDO_PECA -> 422
        mockMvc.perform(post("/api/v1/ordens-servico/{id}/encerrar", osId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"diagnosticoTecnico": "Tentativa pausada."}
                                """))
                .andExpect(status().isUnprocessableContent());

        // Retoma reparo -> EM_REPARO e fecha registro de pausa
        mockMvc.perform(post("/api/v1/ordens-servico/{id}/retomar", osId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusReparo").value("EM_REPARO"))
                .andExpect(jsonPath("$.pausaIniciadaEm").isEmpty())
                .andExpect(jsonPath("$.pausas[0].fimPausa").isNotEmpty());

        // 4. Gestão de peca_estoque e baixa na OS (catálogo + saldo insuficiente + avulsa + soft delete)
        String sku = "FUS-" + suffix.toUpperCase();
        MvcResult pecaRes = mockMvc.perform(post("/api/v1/pecas-estoque")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigoSku": "%s",
                                  "nomeDescricao": "Fusível Vidro 5A 250V",
                                  "categoria": "Eletrônica",
                                  "quantidadeDisponivel": 2,
                                  "estoqueMinimo": 1
                                }
                                """.formatted(sku)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigoSku").value(sku))
                .andReturn();
        long pecaId = objectMapper.readTree(pecaRes.getResponse().getContentAsString()).get("id").asLong();

        // SKU duplicado -> 409
        mockMvc.perform(post("/api/v1/pecas-estoque")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "codigoSku": "%s",
                                  "nomeDescricao": "Outro",
                                  "categoria": "Eletrônica",
                                  "quantidadeDisponivel": 1,
                                  "estoqueMinimo": 0
                                }
                                """.formatted(sku)))
                .andExpect(status().isConflict());

        // Atualizar dados e entrada (+1 -> saldo 3)
        mockMvc.perform(put("/api/v1/pecas-estoque/{id}", pecaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "nomeDescricao": "Fusível Vidro 5A 250V Rápido",
                                  "categoria": "Eletrônica",
                                  "estoqueMinimo": 2
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/v1/pecas-estoque/{id}/entrada", pecaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"quantidade": 1}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeDisponivel").value(3));

        // Baixa maior que o saldo (5 > 3) -> 422 preservando saldo = 3
        mockMvc.perform(post("/api/v1/ordens-servico/{id}/baixas-peca", osId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idPeca": %d, "quantidade": 5}
                                """.formatted(pecaId)))
                .andExpect(status().isUnprocessableContent());

        // Baixa de 2 unidades do catálogo -> saldo cai para 1 (estoqueCritico = true)
        mockMvc.perform(post("/api/v1/ordens-servico/{id}/baixas-peca", osId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idPeca": %d, "quantidade": 2}
                                """.formatted(pecaId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.baixasPeca.length()").value(1))
                .andExpect(jsonPath("$.baixasPeca[0].codigoSku").value(sku))
                .andExpect(jsonPath("$.baixasPeca[0].quantidade").value(2));

        mockMvc.perform(get("/api/v1/pecas-estoque/{id}", pecaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.quantidadeDisponivel").value(1))
                .andExpect(jsonPath("$.estoqueCritico").value(true));

        // Baixa avulsa (idPeca = null)
        mockMvc.perform(post("/api/v1/ordens-servico/{id}/baixas-peca", osId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"descricaoPeca": "Solda estanho 60/40 (consumo avulso)", "quantidade": 1}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.baixasPeca.length()").value(2));

        // Soft delete da peça pelo ADMIN (RNF-04) e bloqueio posterior de baixa
        mockMvc.perform(patch("/api/v1/pecas-estoque/{id}/inativar", pecaId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false))
                .andExpect(jsonPath("$.excluidoEm").isNotEmpty());

        mockMvc.perform(post("/api/v1/ordens-servico/{id}/baixas-peca", osId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"idPeca": %d, "quantidade": 1}
                                """.formatted(pecaId)))
                .andExpect(status().isUnprocessableContent());

        // 5. UC08-E2: encerrar sem diagnóstico -> 422 com mensagem literal
        mockMvc.perform(post("/api/v1/ordens-servico/{id}/encerrar", osId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.detail").value(OrdemServico.MSG_UC08_E2_DIAGNOSTICO_OBRIGATORIO));

        // Registra diagnóstico e encerra OS -> cascata Chamado CONCLUIDO e Equipamento OPERACIONAL
        mockMvc.perform(patch("/api/v1/ordens-servico/{id}/diagnostico", osId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"diagnosticoTecnico": "Substituído fusível primário e refeita solda do conector AC."}
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/ordens-servico/{id}/encerrar", osId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusReparo").value("FINALIZADO"))
                .andExpect(jsonPath("$.dataFim").isNotEmpty())
                .andExpect(jsonPath("$.statusChamado").value("CONCLUIDO"))
                .andExpect(jsonPath("$.equipamentoStatusOperacional").value("OPERACIONAL"));

        mockMvc.perform(get("/api/v1/chamados/{id}", chamadoTriadoId)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + docenteToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusChamado").value("CONCLUIDO"))
                .andExpect(jsonPath("$.dataFechamento").isNotEmpty());

        mockMvc.perform(get("/api/v1/equipamentos/{id}", eq1)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + tecnicoToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusOperacional").value("OPERACIONAL"));

        // Verifica trilha de auditoria para OS, BAIXA_PECA e PECA_ESTOQUE
        Integer logsOs = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM log_auditoria WHERE entidade_afetada = 'ORDEM_SERVICO' AND id_registro_afetado = ?",
                Integer.class,
                osId);
        Integer logsBaixa = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM log_auditoria WHERE entidade_afetada = 'BAIXA_PECA'",
                Integer.class);
        Integer logsPeca = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM log_auditoria WHERE entidade_afetada = 'PECA_ESTOQUE' AND id_registro_afetado = ?",
                Integer.class,
                pecaId);
        assertThat(logsOs).isNotNull().isGreaterThanOrEqualTo(5);
        assertThat(logsBaixa).isNotNull().isGreaterThanOrEqualTo(2);
        assertThat(logsPeca).isNotNull().isGreaterThanOrEqualTo(4);
    }

    private Long criarEquipamento(String token, Long labId, String patrimonio) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/equipamentos")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLaboratorio": %d,
                                  "numeroPatrimonio": "%s",
                                  "categoria": "Instrumentação",
                                  "fabricanteModelo": "Tektronix TBS1052"
                                }
                                """.formatted(labId, patrimonio)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private Long abrirChamado(String token, Long labId, Long eqId, String categoria, String descricao) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/v1/chamados")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "idLabOrigem": %d,
                                  "idEquipamento": %d,
                                  "categoriaProblema": "%s",
                                  "descricaoJustificativa": "%s"
                                }
                                """.formatted(labId, eqId, categoria, descricao)))
                .andExpect(status().isCreated())
                .andReturn();
        return objectMapper.readTree(res.getResponse().getContentAsString()).get("id").asLong();
    }

    private Usuario criarUsuario(String prefix, PerfilAcesso perfil) {
        String id = shortId();
        return usuarioRepository.salvar(Usuario.criar(
                new NomeCompleto(prefix + " " + id),
                new MatriculaSiape("OS" + id),
                EmailInstitucional.of("os." + id + "@ifce.edu.br", List.of("ifce.edu.br")),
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
