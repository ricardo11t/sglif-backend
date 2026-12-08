package ifce.sglif.backend.portalpublico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import ifce.sglif.backend.TestcontainersConfiguration;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivo;
import ifce.sglif.backend.inventario.domain.EquipamentoAtivoRepository;
import ifce.sglif.backend.inventario.domain.StatusOperacionalEquipamento;
import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.laboratorios.domain.LaboratorioRepository;
import ifce.sglif.backend.laboratorios.domain.StatusLaboratorio;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
class PortalPublicoIntegrationTest {

    @Autowired
    private WebApplicationContext context;

    @Autowired
    private LaboratorioRepository laboratorioRepository;

    @Autowired
    private EquipamentoAtivoRepository equipamentoRepository;

    private MockMvc mockMvc;

    @BeforeEach
    void setup() {
        this.mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void devePermitirAcessoAnonimoComEstadosDe05AvisoUc09E1ESemVazarPii() throws Exception {
        String suffix = shortId();
        String bloco = "BLP-" + suffix;

        Laboratorio labOperacional = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Publico OK " + suffix, bloco, "101", "Informática", 30,
                StatusLaboratorio.ATIVO, null, Instant.now()));
        Laboratorio labParcial = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Publico Parcial " + suffix, bloco, "102", "Eletrônica", 20,
                StatusLaboratorio.ATIVO, null, Instant.now()));
        Laboratorio labInterditado = laboratorioRepository.salvar(Laboratorio.criar(
                "Lab Publico Fechado " + suffix, bloco, "103", "Redes", 20,
                StatusLaboratorio.INATIVO, LocalDate.of(2027, 3, 10), Instant.now()));

        equipamentoRepository.salvar(EquipamentoAtivo.criar(
                labOperacional.getId(), "PUB-1-" + suffix, null, "Desktop", "Dell", Instant.now()));

        equipamentoRepository.salvar(EquipamentoAtivo.criar(
                labParcial.getId(), "PUB-2-" + suffix, null, "Osciloscópio", "Tektronix", Instant.now()));
        EquipamentoAtivo emManut = EquipamentoAtivo.criar(
                labParcial.getId(), "PUB-3-" + suffix, null, "Osciloscópio", "Tektronix", Instant.now());
        emManut.iniciarManutencao(Instant.now());
        equipamentoRepository.salvar(emManut);

        EquipamentoAtivo baixado = EquipamentoAtivo.criar(
                labOperacional.getId(), "PUB-4-" + suffix, null, "Monitor", "LG", Instant.now());
        baixado.inativar(false, Instant.now());
        equipamentoRepository.salvar(baixado);

        // 1. Consulta anônima (sem Bearer token) -> 200 OK
        MvcResult listRes = mockMvc.perform(get("/api/v1/public/laboratorios")
                        .param("bloco", bloco))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3))
                .andReturn();

        String body = listRes.getResponse().getContentAsString();
        assertThat(body).doesNotContain("email", "matricula", "siape", "@ifce.edu.br");

        // 2. Detalhe OPERACIONAL
        mockMvc.perform(get("/api/v1/public/laboratorios/{id}", labOperacional.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoOperacional").value("OPERACIONAL"))
                .andExpect(jsonPath("$.equipamentosTotais").value(1))
                .andExpect(jsonPath("$.equipamentosOperacionais").value(1))
                .andExpect(jsonPath("$.mensagemIndisponibilidade").isEmpty())
                .andExpect(jsonPath("$.categoriasEquipamentos[0].categoria").value("Desktop"));

        // 3. Detalhe MANUTENCAO_PARCIAL
        mockMvc.perform(get("/api/v1/public/laboratorios/{id}", labParcial.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoOperacional").value("MANUTENCAO_PARCIAL"))
                .andExpect(jsonPath("$.equipamentosTotais").value(2))
                .andExpect(jsonPath("$.equipamentosOperacionais").value(1))
                .andExpect(jsonPath("$.equipamentosEmManutencao").value(1));

        // 4. Detalhe INTERDITADO (UC09-E1 literal)
        mockMvc.perform(get("/api/v1/public/laboratorios/{id}", labInterditado.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estadoOperacional").value("INTERDITADO"))
                .andExpect(jsonPath("$.mensagemIndisponibilidade").value(
                        "Este laboratório encontra-se temporariamente fechado para reformas/manutenção geral. Previsão de retorno: 10/03/2027"));

        // 5. Filtros públicos anônimos
        mockMvc.perform(get("/api/v1/public/laboratorios/filtros"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.blocos").isArray())
                .andExpect(jsonPath("$.cursos").isArray());

        // Garante isolamento quando filtrado por estadoOperacional
        mockMvc.perform(get("/api/v1/public/laboratorios")
                        .param("bloco", bloco)
                        .param("estadoOperacional", StatusOperacionalEquipamento.class.getSimpleName().isEmpty()
                                ? "INTERDITADO" : "INTERDITADO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(labInterditado.getId()));
    }

    private String shortId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 8);
    }
}
