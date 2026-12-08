package ifce.sglif.backend.usuarios.domain;

import ifce.sglif.backend.shared.domain.BusinessRuleException;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

public record EmailInstitucional(String valor) {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    public EmailInstitucional {
        if (valor == null || valor.isBlank()) {
            throw new BusinessRuleException("INVALID_EMAIL", "E-mail institucional é obrigatório.");
        }
        String normalized = valor.trim().toLowerCase(Locale.ROOT);
        if (normalized.length() > 100 || !EMAIL_PATTERN.matcher(normalized).matches()) {
            throw new BusinessRuleException("INVALID_EMAIL", "Formato de e-mail institucional inválido.");
        }
        valor = normalized;
    }

    public static EmailInstitucional of(String raw, List<String> allowedDomains) {
        EmailInstitucional email = new EmailInstitucional(raw);
        if (!email.pertenceAosDominios(allowedDomains)) {
            throw new BusinessRuleException(
                    "INVALID_EMAIL_DOMAIN",
                    "E-mail deve pertencer a um domínio institucional válido (" + String.join(", ", allowedDomains) + ").");
        }
        return email;
    }

    public boolean pertenceAosDominios(List<String> allowedDomains) {
        if (allowedDomains == null || allowedDomains.isEmpty()) {
            return true;
        }
        int atIndex = valor.indexOf('@');
        if (atIndex < 0) {
            return false;
        }
        String domain = valor.substring(atIndex + 1);
        for (String allowed : allowedDomains) {
            String normalizedAllowed = allowed.trim().toLowerCase(Locale.ROOT);
            if (domain.equals(normalizedAllowed) || domain.endsWith("." + normalizedAllowed)) {
                return true;
            }
        }
        return false;
    }
}
