package ember.server.question.imports;

import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;

/**
 * 生成批量导入模板（CSV / XLSX）。
 */
@Component
class QuestionImportTemplate {

    private static final String SAMPLE_OPTIONS = """
            [{"key":"A","content":"选项一","correct":true,"sortOrder":0},{"key":"B","content":"选项二","correct":false,"sortOrder":1}]"""
            .trim();

    private static final String[] SAMPLE_ROW = {
            "高等数学", "第一章", "单选题", "1 + 1 = ?", SAMPLE_OPTIONS, "", "基础加法", "1", "zh-CN", "草稿"
    };

    byte[] csv() {
        StringBuilder builder = new StringBuilder();
        builder.append(String.join(",", QuestionImportParser.COLUMN_LABELS)).append("\r\n");
        for (int i = 0; i < SAMPLE_ROW.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(escapeCsv(SAMPLE_ROW[i]));
        }
        builder.append("\r\n");
        return builder.toString().getBytes(StandardCharsets.UTF_8);
    }

    byte[] xlsx() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("题目导入");
            CellStyle headerStyle = workbook.createCellStyle();
            Font font = workbook.createFont();
            font.setBold(true);
            headerStyle.setFont(font);

            Row header = sheet.createRow(0);
            for (int i = 0; i < QuestionImportParser.COLUMN_LABELS.size(); i++) {
                var cell = header.createCell(i);
                cell.setCellValue(QuestionImportParser.COLUMN_LABELS.get(i));
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(i, 20 * 256);
            }
            Row sample = sheet.createRow(1);
            for (int i = 0; i < SAMPLE_ROW.length; i++) {
                sample.createCell(i).setCellValue(SAMPLE_ROW[i]);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }
}
