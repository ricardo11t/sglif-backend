package ifce.sglif.backend.usuarios.application;

import java.util.List;

public interface ImportacaoUsuariosParser {

    ParsedSpreadsheet parse(String filename, byte[] content);

    record ParsedSpreadsheet(List<String> headers, List<RawRow> rows) {
    }

    record RawRow(
            int lineNumber,
            String nomeCompleto,
            String matriculaSiape,
            String emailInstitucional,
            String perfilAcesso,
            String senha) {
    }
}
