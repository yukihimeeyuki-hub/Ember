package ember.server.question.imports;

import ember.server.common.api.ApiResponse;
import ember.server.common.exception.BusinessException;
import ember.server.security.AdminPrincipal;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/questions/import")
public class QuestionImportController {

    private static final String PERMISSION = "question:import";

    private final QuestionImportService importService;
    private final QuestionImportTemplate template;

    public QuestionImportController(QuestionImportService importService, QuestionImportTemplate template) {
        this.importService = importService;
        this.template = template;
    }

    @GetMapping("/template")
    public ResponseEntity<byte[]> downloadTemplate(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @RequestParam(defaultValue = "xlsx") String format) {
        principal.requirePermission(PERMISSION);
        if ("csv".equalsIgnoreCase(format)) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=question-import-template.csv")
                    .contentType(new MediaType("text", "csv", java.nio.charset.StandardCharsets.UTF_8))
                    .body(template.csv());
        }
        if (!"xlsx".equalsIgnoreCase(format)) {
            throw new BusinessException("模板格式仅支持 xlsx 或 csv");
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=question-import-template.xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(template.xlsx());
    }

    @PostMapping("/preview")
    public ApiResponse<ImportResult> preview(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @RequestParam("file") MultipartFile file) {
        principal.requirePermission(PERMISSION);
        return ApiResponse.ok(importService.preview(file, principal));
    }

    @PostMapping
    public ApiResponse<ImportResult> commit(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @RequestParam("file") MultipartFile file) {
        principal.requirePermission(PERMISSION);
        return ApiResponse.ok(importService.commit(file, principal));
    }
}
