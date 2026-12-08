package ifce.sglif.backend.chamados.domain;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.time.Instant;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class ChamadoTest {

    private static final Instant AGORA = Instant.parse("2026-12-08T10:00:00Z");

    @Test
    void deveAbrirEConcluirMovimentacaoConformeDe01() {
        Chamado chamado = Chamado.abrirMovimentacao(
                "CHM-20261208-001",
                10L,
                1L,
                2L,
                50L,
                "Transferência para aula prática.",
                AGORA);

        assertThat(chamado.getTipoChamado()).isEqualTo(TipoChamado.MOVIMENTACAO);
        assertThat(chamado.getStatusChamado()).isEqualTo(StatusChamado.ABERTO);
        assertThat(chamado.getDataFechamento()).isNull();

        Instant fechamento = AGORA.plusSeconds(120);
        chamado.confirmarRecebimento(fechamento);

        assertThat(chamado.getStatusChamado()).isEqualTo(StatusChamado.CONCLUIDO);
        assertThat(chamado.getDataFechamento()).isEqualTo(fechamento);

        assertThatThrownBy(() -> chamado.confirmarRecebimento(fechamento.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> chamado.cancelar("Tentativa após conclusão", fechamento.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deveExigirMotivoObrigatorioAoCancelarChamado() {
        Chamado chamado = Chamado.abrirMovimentacao(
                "CHM-20261208-002",
                10L,
                1L,
                2L,
                50L,
                "Remanejamento solicitado.",
                AGORA);

        assertThatThrownBy(() -> chamado.cancelar("   ", AGORA.plusSeconds(30)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("motivo do cancelamento");

        Instant canceladoEm = AGORA.plusSeconds(60);
        chamado.cancelar("Aula movida para o bloco origem.", canceladoEm);

        assertThat(chamado.getStatusChamado()).isEqualTo(StatusChamado.CANCELADO);
        assertThat(chamado.getMotivoCancelamento()).isEqualTo("Aula movida para o bloco origem.");
        assertThat(chamado.getDataFechamento()).isEqualTo(canceladoEm);
    }

    @Test
    void deveRejeitarConfirmacaoRecebimentoEmChamadoDeManutencao() {
        Chamado manutencao = Chamado.abrirManutencaoAutomatica(
                "CHM-20261208-003",
                10L,
                1L,
                50L,
                CategoriaProblema.HARDWARE,
                "Fonte não liga.",
                AGORA);

        assertThat(manutencao.getTipoChamado()).isEqualTo(TipoChamado.MANUTENCAO);
        assertThat(manutencao.getStatusChamado()).isEqualTo(StatusChamado.ABERTO);

        assertThatThrownBy(() -> manutencao.confirmarRecebimento(AGORA.plusSeconds(15)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deveExigirDocentePresenteApenasParaAlunoUc11E1ECumprirDe01NaTriagemEConclusao() {
        assertThatThrownBy(() -> Chamado.abrirManutencaoManual(
                "CHM-20261208-010",
                20L,
                true,
                null,
                1L,
                50L,
                CategoriaProblema.HARDWARE,
                "PC sem sinal de vídeo.",
                AGORA))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining(Chamado.MSG_UC11_E1_DOCENTE_OBRIGATORIO);

        Chamado alunoChamado = Chamado.abrirManutencaoManual(
                "CHM-20261208-011",
                20L,
                true,
                30L,
                1L,
                null,
                CategoriaProblema.ELETRICA_INFRA,
                "Tomada da bancada 3 em curto.",
                AGORA);
        assertThat(alunoChamado.getIdDocentePresente()).isEqualTo(30L);
        assertThat(alunoChamado.getPrioridade()).isEqualTo(PrioridadeChamado.MEDIA);
        assertThat(alunoChamado.getStatusChamado()).isEqualTo(StatusChamado.ABERTO);

        // UC07-E1 antes da triagem retorna para ABERTO após resposta
        alunoChamado.solicitarInformacao(AGORA.plusSeconds(30));
        assertThat(alunoChamado.getStatusChamado()).isEqualTo(StatusChamado.AGUARDANDO_INFORMACAO);
        alunoChamado.responderInformacao(AGORA.plusSeconds(60));
        assertThat(alunoChamado.getStatusChamado()).isEqualTo(StatusChamado.ABERTO);

        // Docente abre sem informar docente presente (não obrigatório)
        Chamado docenteChamado = Chamado.abrirManutencaoManual(
                "CHM-20261208-012",
                30L,
                false,
                null,
                1L,
                51L,
                CategoriaProblema.REDE_INTERNET,
                "Sem link Ethernet.",
                AGORA);
        assertThat(docenteChamado.getIdDocentePresente()).isNull();

        // Triagem UC07 e UC07-E1 após triagem retorna para EM_ATENDIMENTO
        Instant triagemEm = AGORA.plusSeconds(90);
        docenteChamado.triar(CategoriaProblema.SOFTWARE, PrioridadeChamado.ALTA, 40L, triagemEm);
        assertThat(docenteChamado.getStatusChamado()).isEqualTo(StatusChamado.EM_ATENDIMENTO);
        assertThat(docenteChamado.getPrioridade()).isEqualTo(PrioridadeChamado.ALTA);
        assertThat(docenteChamado.getIdTecnicoAtribuido()).isEqualTo(40L);
        assertThat(docenteChamado.getDataTriagem()).isEqualTo(triagemEm);

        docenteChamado.solicitarInformacao(AGORA.plusSeconds(120));
        assertThat(docenteChamado.getStatusChamado()).isEqualTo(StatusChamado.AGUARDANDO_INFORMACAO);
        docenteChamado.responderInformacao(AGORA.plusSeconds(150));
        assertThat(docenteChamado.getStatusChamado()).isEqualTo(StatusChamado.EM_ATENDIMENTO);

        Instant concluidoEm = AGORA.plusSeconds(300);
        docenteChamado.concluirPorOrdemServico(concluidoEm);
        assertThat(docenteChamado.getStatusChamado()).isEqualTo(StatusChamado.CONCLUIDO);
        assertThat(docenteChamado.getDataFechamento()).isEqualTo(concluidoEm);

        assertThatThrownBy(() -> docenteChamado.triar(
                CategoriaProblema.HARDWARE, PrioridadeChamado.CRITICA, 40L, concluidoEm.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> docenteChamado.solicitarInformacao(concluidoEm.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void deveExecutarFluxoDeSolicitacaoDeAcessoUc04EDuplicidadeUc04E1() {
        LocalDate inicio = LocalDate.of(2026, 12, 10);
        LocalDate fim = LocalDate.of(2026, 12, 20);

        assertThatThrownBy(() -> Chamado.abrirSolicitacaoAcesso(
                "CHM-20261208-050", 30L, 1L, fim, inicio, "Pesquisa", AGORA))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("igual ou posterior");

        Chamado solicitacao = Chamado.abrirSolicitacaoAcesso(
                "CHM-20261208-051", 30L, 1L, inicio, fim, "Projeto de extensão.", AGORA);
        assertThat(solicitacao.getTipoChamado()).isEqualTo(TipoChamado.SOLICITACAO_ACESSO);
        assertThat(solicitacao.getStatusChamado()).isEqualTo(StatusChamado.ABERTO);
        assertThat(solicitacao.getPeriodoAcessoInicio()).isEqualTo(inicio);
        assertThat(solicitacao.getPeriodoAcessoFim()).isEqualTo(fim);
        assertThat(Chamado.formatUc04E1(solicitacao.getProtocolo()))
                .isEqualTo("Você já possui uma solicitação em andamento para este laboratório (Protocolo #CHM-20261208-051)");

        Instant aprovadoEm = AGORA.plusSeconds(120);
        solicitacao.aprovarSolicitacaoAcesso(aprovadoEm);
        assertThat(solicitacao.getStatusChamado()).isEqualTo(StatusChamado.CONCLUIDO);
        assertThat(solicitacao.getDataFechamento()).isEqualTo(aprovadoEm);

        assertThatThrownBy(() -> solicitacao.indeferirSolicitacaoAcesso("Tarde", aprovadoEm.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);

        Chamado paraIndeferir = Chamado.abrirSolicitacaoAcesso(
                "CHM-20261208-052", 31L, 2L, inicio, fim, "Aula extra.", AGORA);
        assertThatThrownBy(() -> paraIndeferir.indeferirSolicitacaoAcesso("   ", AGORA.plusSeconds(10)))
                .isInstanceOf(BusinessRuleException.class);
        paraIndeferir.indeferirSolicitacaoAcesso("Laboratório reservado no horário.", AGORA.plusSeconds(20));
        assertThat(paraIndeferir.getStatusChamado()).isEqualTo(StatusChamado.CANCELADO);
        assertThat(paraIndeferir.getMotivoCancelamento()).isEqualTo("Laboratório reservado no horário.");
    }
}
