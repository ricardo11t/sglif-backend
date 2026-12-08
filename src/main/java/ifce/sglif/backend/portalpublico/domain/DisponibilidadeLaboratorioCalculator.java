package ifce.sglif.backend.portalpublico.domain;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

public final class DisponibilidadeLaboratorioCalculator {

    private static final DateTimeFormatter DATA_BR = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private DisponibilidadeLaboratorioCalculator() {
    }

    public static EstadoOperacionalLaboratorio calcularEstado(
            String statusCadastro,
            int equipamentosComDefeito,
            int equipamentosEmManutencao,
            int chamadosManutencaoAbertos) {
        if ("INATIVO".equalsIgnoreCase(statusCadastro)) {
            return EstadoOperacionalLaboratorio.INTERDITADO;
        }
        if (equipamentosComDefeito > 0
                || equipamentosEmManutencao > 0
                || chamadosManutencaoAbertos > 0) {
            return EstadoOperacionalLaboratorio.MANUTENCAO_PARCIAL;
        }
        return EstadoOperacionalLaboratorio.OPERACIONAL;
    }

    public static String formatarMensagemIndisponibilidade(
            EstadoOperacionalLaboratorio estado,
            LocalDate previsaoRetorno) {
        if (estado != EstadoOperacionalLaboratorio.INTERDITADO) {
            return null;
        }
        String retorno = previsaoRetorno != null ? previsaoRetorno.format(DATA_BR) : "A definir";
        return "Este laboratório encontra-se temporariamente fechado para reformas/manutenção geral. Previsão de retorno: "
                + retorno;
    }
}
