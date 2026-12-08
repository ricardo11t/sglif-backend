package ifce.sglif.backend.usuarios.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import ifce.sglif.backend.shared.domain.ImportacaoValidationException;
import ifce.sglif.backend.usuarios.application.ImportacaoUsuariosParser.ParsedSpreadsheet;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;

class CommonsCsvAndPoiImportacaoParserTest {

    private final CommonsCsvAndPoiImportacaoParser parser = new CommonsCsvAndPoiImportacaoParser();

    @Test
    void parseCsvComBomEDelimitadorPontoEVirgula() {
        String csv = "\uFEFFnome_completo;matricula_siape;email_institucional;perfil_acesso;senha\n"
                + "Ana Paula;20261001;ana.paula@aluno.ifce.edu.br;ALUNO;Senha@123\n"
                + "Prof Carlos;SIAPE901;carlos@ifce.edu.br;DOCENTE;\n";

        ParsedSpreadsheet sheet = parser.parse("usuarios.csv", csv.getBytes(StandardCharsets.UTF_8));

        assertThat(sheet.headers()).containsExactly(
                "nome_completo", "matricula_siape", "email_institucional", "perfil_acesso", "senha");
        assertThat(sheet.rows()).hasSize(2);
        assertThat(sheet.rows().get(0).lineNumber()).isEqualTo(2);
        assertThat(sheet.rows().get(0).nomeCompleto()).isEqualTo("Ana Paula");
        assertThat(sheet.rows().get(1).senha()).isEmpty();
    }

    @Test
    void parseXlsxViaPoiComCelulaNumericaELinhaEmBranco() throws Exception {
        byte[] bytes;
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Usuarios");
            Row header = sheet.createRow(0);
            header.createCell(0).setCellValue("nome_completo");
            header.createCell(1).setCellValue("matricula_siape");
            header.createCell(2).setCellValue("email_institucional");
            header.createCell(3).setCellValue("perfil_acesso");

            Row row1 = sheet.createRow(1);
            row1.createCell(0).setCellValue("Aluno XLSX");
            row1.createCell(1).setCellValue(20265544);
            row1.createCell(2).setCellValue("aluno.xlsx@aluno.ifce.edu.br");
            row1.createCell(3).setCellValue("ALUNO");

            sheet.createRow(2); // linha em branco deve ser ignorada
            workbook.write(out);
            bytes = out.toByteArray();
        }

        ParsedSpreadsheet parsed = parser.parse("lote.xlsx", bytes);
        assertThat(parsed.rows()).hasSize(1);
        assertThat(parsed.rows().getFirst().lineNumber()).isEqualTo(2);
        assertThat(parsed.rows().getFirst().matriculaSiape()).isEqualTo("20265544");
        assertThat(parsed.rows().getFirst().perfilAcesso()).isEqualTo("ALUNO");
    }

    @Test
    void rejeitaExtensaoInvalidaLinhaInconsistenteEXlsxCorrompido() {
        assertThatThrownBy(() -> parser.parse("usuarios.txt", "abc".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(ImportacaoValidationException.class);

        String csvInconsistente = "nome_completo,matricula_siape,email_institucional,perfil_acesso\n"
                + "Joao,2026001\n";
        assertThatThrownBy(() -> parser.parse("inconsistente.csv", csvInconsistente.getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(ImportacaoValidationException.class)
                .satisfies(ex -> {
                    ImportacaoValidationException validationEx = (ImportacaoValidationException) ex;
                    assertThat(validationEx.getErros()).hasSize(1);
                    assertThat(validationEx.getErros().getFirst().linha()).isEqualTo(2);
                });

        assertThatThrownBy(() -> parser.parse("corrompido.xlsx", "not-a-zip".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(ImportacaoValidationException.class);
    }
}
