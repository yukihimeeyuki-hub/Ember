package ember.server.question.imports;

import ember.server.common.exception.BusinessException;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * 解析 CSV / Excel 导入文件为统一行结构，负责格式与表头识别。
 */
@Component
class QuestionImportParser {

    static final List<String> COLUMNS = List.of(
            "subject", "category", "type", "stem", "options", "answer", "analysis", "difficulty", "language", "status"
    );

    static final List<String> COLUMN_LABELS = List.of(
            "科目", "分类", "题型", "题干", "选项", "参考答案", "解析", "难度", "语言", "状态"
    );

    private static final int MAX_ROWS = 2000;

    private static final Map<String, String> HEADER_ALIASES = Map.ofEntries(
            Map.entry("科目", "subject"),
            Map.entry("subject", "subject"),
            Map.entry("分类", "category"),
            Map.entry("章节", "category"),
            Map.entry("category", "category"),
            Map.entry("题型", "type"),
            Map.entry("type", "type"),
            Map.entry("题干", "stem"),
            Map.entry("stem", "stem"),
            Map.entry("选项", "options"),
            Map.entry("options", "options"),
            Map.entry("答案", "answer"),
            Map.entry("参考答案", "answer"),
            Map.entry("answer", "answer"),
            Map.entry("解析", "analysis"),
            Map.entry("analysis", "analysis"),
            Map.entry("难度", "difficulty"),
            Map.entry("difficulty", "difficulty"),
            Map.entry("语言", "language"),
            Map.entry("language", "language"),
            Map.entry("状态", "status"),
            Map.entry("status", "status")
    );

    List<ParsedRow> parse(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("请选择要导入的文件");
        }
        String filename = file.getOriginalFilename() == null
                ? "" : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        try {
            if (filename.endsWith(".xlsx") || filename.endsWith(".xls")) {
                return parseExcel(file);
            }
            if (filename.endsWith(".csv") || filename.endsWith(".txt")) {
                return parseCsv(file);
            }
        } catch (IOException ex) {
            throw new BusinessException("文件解析失败，请确认文件未损坏且格式正确");
        }
        throw new BusinessException("仅支持 .xlsx、.xls、.csv 格式的导入文件");
    }

    private List<ParsedRow> parseCsv(MultipartFile file) throws IOException {
        String content = new String(file.getBytes(), StandardCharsets.UTF_8);
        if (content.startsWith("\uFEFF")) {
            content = content.substring(1);
        }
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setIgnoreHeaderCase(true)
                .setIgnoreEmptyLines(true)
                .setTrim(true)
                .get();
        List<ParsedRow> rows = new ArrayList<>();
        try (CSVParser parser = format.parse(new StringReader(content))) {
            Map<String, Integer> header = resolveHeader(parser.getHeaderMap());
            int index = 1;
            for (CSVRecord record : parser) {
                index++;
                rows.add(toRow(index, header, value -> cell(record, value)));
                checkRowLimit(rows);
            }
        }
        return rows;
    }

    private List<ParsedRow> parseExcel(MultipartFile file) throws IOException {
        try (Workbook workbook = WorkbookFactory.create(file.getInputStream())) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            Row headerRow = sheet.getRow(sheet.getFirstRowNum());
            if (headerRow == null) {
                throw new BusinessException("导入文件缺少表头行");
            }
            List<String> names = new ArrayList<>();
            headerRow.forEach(cell -> names.add(formatter.formatCellValue(cell)));
            Map<String, Integer> header = resolveHeader(names);
            List<ParsedRow> rows = new ArrayList<>();
            for (int i = sheet.getFirstRowNum() + 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }
                int rowNumber = i + 1;
                rows.add(toRow(rowNumber, header, column -> {
                    var cell = row.getCell(column);
                    return cell == null ? "" : formatter.formatCellValue(cell);
                }));
                checkRowLimit(rows);
            }
            return rows;
        }
    }

    private void checkRowLimit(List<ParsedRow> rows) {
        if (rows.size() > MAX_ROWS) {
            throw new BusinessException("单次最多导入 " + MAX_ROWS + " 行，请拆分文件后重试");
        }
    }

    private Map<String, Integer> resolveHeader(Map<String, Integer> headerMap) {
        Map<String, Integer> resolved = new HashMap<>();
        for (Map.Entry<String, Integer> entry : headerMap.entrySet()) {
            String column = HEADER_ALIASES.get(normalize(entry.getKey()));
            if (column != null && !resolved.containsKey(column)) {
                resolved.put(column, entry.getValue());
            }
        }
        validateHeader(resolved);
        return resolved;
    }

    private Map<String, Integer> resolveHeader(List<String> names) {
        Map<String, Integer> resolved = new HashMap<>();
        int index = 0;
        for (String name : names) {
            String column = HEADER_ALIASES.get(normalize(name));
            if (column != null && !resolved.containsKey(column)) {
                resolved.put(column, index);
            }
            index++;
        }
        validateHeader(resolved);
        return resolved;
    }

    private String normalize(String name) {
        return name == null ? "" : name.trim().toLowerCase(Locale.ROOT);
    }

    private void validateHeader(Map<String, Integer> resolved) {
        List<String> missing = COLUMNS.stream()
                .filter(column -> !resolved.containsKey(column))
                .map(column -> COLUMN_LABELS.get(COLUMNS.indexOf(column)))
                .toList();
        if (!missing.isEmpty()) {
            throw new BusinessException("导入文件缺少必需列：" + String.join("、", missing));
        }
    }

    private ParsedRow toRow(int rowNumber, Map<String, Integer> header, CellValue cellValue) {
        return new ParsedRow(
                rowNumber,
                cellValue.get(header.get("subject")),
                cellValue.get(header.get("category")),
                cellValue.get(header.get("type")),
                cellValue.get(header.get("stem")),
                cellValue.get(header.get("options")),
                cellValue.get(header.get("answer")),
                cellValue.get(header.get("analysis")),
                cellValue.get(header.get("difficulty")),
                cellValue.get(header.get("language")),
                cellValue.get(header.get("status"))
        );
    }

    private String cell(CSVRecord record, int index) {
        if (index >= record.size()) {
            return "";
        }
        String value = record.get(index);
        return value == null ? "" : value;
    }

    @FunctionalInterface
    private interface CellValue {
        String get(int index);
    }
}
