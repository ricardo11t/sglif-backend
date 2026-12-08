package ifce.sglif.backend.usuarios.infrastructure;

import ifce.sglif.backend.shared.domain.ImportacaoValidationException;
import ifce.sglif.backend.shared.domain.ImportacaoValidationException.ErroImportacao;
import ifce.sglif.backend.usuarios.application.ImportacaoUsuariosParser;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.openxml4j.util.ZipSecureFile;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

@Component
public class CommonsCsvAndPoiImportacaoParser implements ImportacaoUsuariosParser {

    static {
        ZipSecureFile.setMinInflateRatio(0.01);
    }

    @Override
    public ParsedSpreadsheet parse(String filename, byte[] content) {
        String lower = filename == null ? "" : filename.trim().toLowerCase(Locale.ROOT);
        if (lower.endsWith(".xlsx")) {
            return parseXlsx(content);
        }
        if (lower.endsWith(".csv") || lower.isEmpty()) {
            return parseCsv(content);
        }
        throw new ImportacaoValidationException(0, List.of(
                new ErroImportacao(1, "arquivo", filename, "Formato não suportado. Envie um arquivo .csv ou .xlsx.")));
    }

    private ParsedSpreadsheet parseCsv(byte[] content) {
        String raw = new String(content, StandardCharsets.UTF_8);
        if (!raw.isEmpty() && raw.charAt(0) == '\uFEFF') {
            raw = raw.substring(1);
        }

        String firstLine = raw.lines().findFirst().orElse("");
        char delimiter = countChar(firstLine, ';') > countChar(firstLine, ',') ? ';' : ',';

        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(delimiter)
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreSurroundingSpaces(true)
                .setIgnoreEmptyLines(true)
                .get();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                new ByteArrayInputStream(raw.getBytes(StandardCharsets.UTF_8)), StandardCharsets.UTF_8));
             CSVParser csvParser = format.parse(reader)) {

            Map<String, Integer> headerMap = normalizeHeaderMap(csvParser.getHeaderNames());
            List<RawRow> rows = new ArrayList<>();
            List<ErroImportacao> structuralErrors = new ArrayList<>();

            for (CSVRecord record : csvParser) {
                int lineNumber = (int) record.getRecordNumber() + 1;
                if (!record.isConsistent()) {
                    structuralErrors.add(new ErroImportacao(
                            lineNumber,
                            "linha",
                            "",
                            "Quantidade de colunas inconsistente com o cabeçalho."));
                    continue;
                }
                rows.add(new RawRow(
                        lineNumber,
                        getCsvValue(record, headerMap, "nome_completo"),
                        getCsvValue(record, headerMap, "matricula_siape"),
                        getCsvValue(record, headerMap, "email_institucional"),
                        getCsvValue(record, headerMap, "perfil_acesso"),
                        getCsvValue(record, headerMap, "senha")));
            }

            if (!structuralErrors.isEmpty()) {
                throw new ImportacaoValidationException(rows.size() + structuralErrors.size(), structuralErrors);
            }

            return new ParsedSpreadsheet(new ArrayList<>(headerMap.keySet()), rows);
        } catch (ImportacaoValidationException ex) {
            throw ex;
        } catch (IOException | IllegalArgumentException ex) {
            throw new ImportacaoValidationException(0, List.of(
                    new ErroImportacao(1, "arquivo", "", "Arquivo CSV inválido ou corrompido.")));
        }
    }

    private ParsedSpreadsheet parseXlsx(byte[] content) {
        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(content))) {
            if (workbook.getNumberOfSheets() == 0) {
                throw new ImportacaoValidationException(0, List.of(
                        new ErroImportacao(1, "arquivo", "", "Planilha XLSX sem abas.")));
            }
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter(Locale.ROOT);

            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) {
                throw new ImportacaoValidationException(0, List.of(
                        new ErroImportacao(1, "arquivo", "", "Planilha XLSX sem linha de cabeçalho.")));
            }

            List<String> rawHeaders = new ArrayList<>();
            int lastCell = Math.max(headerRow.getLastCellNum(), 0);
            for (int c = 0; c < lastCell; c++) {
                rawHeaders.add(readCell(headerRow.getCell(c), formatter));
            }
            Map<String, Integer> headerMap = normalizeHeaderMap(rawHeaders);

            List<RawRow> rows = new ArrayList<>();
            int firstDataRow = sheet.getFirstRowNum() + 1;
            int lastDataRow = sheet.getLastRowNum();
            for (int r = firstDataRow; r <= lastDataRow; r++) {
                Row row = sheet.getRow(r);
                if (row == null || isRowBlank(row, formatter)) {
                    continue;
                }
                rows.add(new RawRow(
                        r + 1,
                        getXlsxValue(row, headerMap, "nome_completo", formatter),
                        getXlsxValue(row, headerMap, "matricula_siape", formatter),
                        getXlsxValue(row, headerMap, "email_institucional", formatter),
                        getXlsxValue(row, headerMap, "perfil_acesso", formatter),
                        getXlsxValue(row, headerMap, "senha", formatter)));
            }
            return new ParsedSpreadsheet(new ArrayList<>(headerMap.keySet()), rows);
        } catch (ImportacaoValidationException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new ImportacaoValidationException(0, List.of(
                    new ErroImportacao(1, "arquivo", "", "Arquivo XLSX inválido ou corrompido.")));
        }
    }

    private Map<String, Integer> normalizeHeaderMap(List<String> headers) {
        Map<String, Integer> map = new LinkedHashMap<>();
        for (int i = 0; i < headers.size(); i++) {
            String key = headers.get(i) == null ? "" : headers.get(i).trim().toLowerCase(Locale.ROOT);
            if (!key.isEmpty()) {
                map.putIfAbsent(key, i);
            }
        }
        return map;
    }

    private String getCsvValue(CSVRecord record, Map<String, Integer> headerMap, String column) {
        Integer idx = headerMap.get(column);
        if (idx == null || idx >= record.size()) {
            return null;
        }
        return record.get(idx);
    }

    private String getXlsxValue(Row row, Map<String, Integer> headerMap, String column, DataFormatter formatter) {
        Integer idx = headerMap.get(column);
        if (idx == null) {
            return null;
        }
        return readCell(row.getCell(idx), formatter);
    }

    private String readCell(Cell cell, DataFormatter formatter) {
        if (cell == null) {
            return "";
        }
        if (cell.getCellType() == CellType.NUMERIC && !DateUtil.isCellDateFormatted(cell)) {
            BigDecimal bd = BigDecimal.valueOf(cell.getNumericCellValue()).stripTrailingZeros();
            if (bd.scale() <= 0) {
                return bd.toPlainString();
            }
        }
        return formatter.formatCellValue(cell).trim();
    }

    private boolean isRowBlank(Row row, DataFormatter formatter) {
        int lastCell = Math.max(row.getLastCellNum(), 0);
        for (int c = 0; c < lastCell; c++) {
            if (!readCell(row.getCell(c), formatter).isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private int countChar(String text, char target) {
        int count = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == target) {
                count++;
            }
        }
        return count;
    }
}
