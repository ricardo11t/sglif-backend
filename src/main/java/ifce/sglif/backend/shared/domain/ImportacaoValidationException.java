package ifce.sglif.backend.shared.domain;

import java.util.List;

/**
 * Thrown when batch user import validation fails, aborting the entire transaction atomically (UC01-E2).
 */
public class ImportacaoValidationException extends BusinessRuleException {

    private final int totalLinhas;
    private final List<ErroImportacao> erros;

    public ImportacaoValidationException(int totalLinhas, List<ErroImportacao> erros) {
        super("IMPORT_VALIDATION_FAILED",
                "Falha na validação da planilha de importação. Nenhum usuário foi inserido.");
        this.totalLinhas = totalLinhas;
        this.erros = List.copyOf(erros);
    }

    public int getTotalLinhas() {
        return totalLinhas;
    }

    public List<ErroImportacao> getErros() {
        return erros;
    }

    public record ErroImportacao(int linha, String coluna, String valor, String mensagem) {
    }
}
