package ifce.sglif.backend.usuarios.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;

public record NomeCompleto(String valor) {

    public NomeCompleto {
        if (valor == null || valor.isBlank()) {
            throw new BusinessRuleException("INVALID_NOME", "Nome completo é obrigatório.");
        }
        String trimmed = valor.trim().replaceAll("\\s+", " ");
        if (trimmed.length() < 2 || trimmed.length() > 100) {
            throw new BusinessRuleException("INVALID_NOME", "Nome completo deve ter entre 2 e 100 caracteres.");
        }
        valor = trimmed;
    }
}
