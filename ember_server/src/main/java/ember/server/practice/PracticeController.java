package ember.server.practice;

import ember.server.common.api.ApiResponse;
import ember.server.security.AdminPrincipal;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class PracticeController {

    private final GradingService gradingService;
    private final PaperService paperService;

    public PracticeController(GradingService gradingService, PaperService paperService) {
        this.gradingService = gradingService;
        this.paperService = paperService;
    }

    @PostMapping("/api/questions/{id}/grade")
    public ApiResponse<GradeResponse> grade(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody GradeRequest request) {
        principal.requirePermission("question:view");
        return ApiResponse.ok(gradingService.gradeById(id, request.answers(), principal));
    }

    @PostMapping("/api/papers/generate")
    public ApiResponse<PaperResponse> generate(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @Valid @RequestBody PaperRequest request) {
        principal.requirePermission("question:view");
        return ApiResponse.ok(paperService.generate(request, principal));
    }
}
