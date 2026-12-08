package ifce.sglif.backend.laboratorios.application;

import ifce.sglif.backend.laboratorios.domain.Laboratorio;
import ifce.sglif.backend.shared.domain.ResourceConflictException;
import java.util.Locale;

final class LaboratorioConflictHelper {

    private LaboratorioConflictHelper() {
    }

    static ResourceConflictException conflictException(Laboratorio existente) {
        String blocoRaw = existente.getBloco();
        String salaRaw = existente.getSala();
        String blocoLabel = blocoRaw.toLowerCase(Locale.ROOT).startsWith("bloco ")
                ? blocoRaw
                : "Bloco " + blocoRaw;
        String salaLabel = salaRaw.toLowerCase(Locale.ROOT).startsWith("sala ")
                ? salaRaw
                : "Sala " + salaRaw;
        String msg = "Espaço físico ocupado: O " + blocoLabel + " - " + salaLabel
                + " já pertence ao " + existente.getNomeIdentificacao();
        return new ResourceConflictException("LAB_SPACE_CONFLICT", msg);
    }
}
