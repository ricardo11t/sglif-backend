package ifce.sglif.backend.usuarios.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;

public record MatriculaSiape(String valor) {

    public MatriculaSiape {
        if (valor == null || valor.isBlank()) {
            throw new BusinessRuleException("INVALID_MATRICULA", "Matrícula ou SIAPE é obrigatório.");
        }
        String trimmed = valor.trim();
        if (trimmed.length() < 3 || trimmed.length() > 20 || trimmed.chars().anyMatch(Character::isWhitespace)) {
            throw new BusinessRuleException(
                    "INVALID_MATRICULA",
                    "Matrícula ou SIAPE deve ter entre 3 e 20 caracteres sem espaços.");
        }
        valor = trimmed;
    }
}
