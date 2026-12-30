package ember.server.question.web;

import ember.server.common.api.ApiResponse;
import ember.server.common.api.PageResult;
import ember.server.question.entity.QuestionStatus;
import ember.server.question.entity.QuestionType;
import ember.server.question.service.QuestionService;
import ember.server.security.AdminPrincipal;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/questions")
public class QuestionController {

    private final QuestionService service;

    public QuestionController(QuestionService service) {
        this.service = service;
    }

    @GetMapping
    public ApiResponse<PageResult<QuestionResponse>> list(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long subjectId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) QuestionType type,
            @RequestParam(required = false) QuestionStatus status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size) {
        principal.requirePermission("question:view");
        return ApiResponse.ok(service.list(keyword, subjectId, categoryId, type, status, page, size, principal));
    }

    @PostMapping
    public ApiResponse<QuestionResponse> create(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @Valid @RequestBody QuestionRequest request) {
        principal.requirePermission("question:create");
        return ApiResponse.ok(service.create(request, principal));
    }

    @PutMapping("/{id}")
    public ApiResponse<QuestionResponse> update(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody QuestionRequest request) {
        principal.requirePermission("question:update");
        if (request.status() == QuestionStatus.PUBLISHED || request.status() == QuestionStatus.ARCHIVED) {
            principal.requirePermission("question:publish");
        }
        return ApiResponse.ok(service.update(id, request, principal));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id) {
        principal.requirePermission("question:delete");
        service.delete(id, principal);
        return ApiResponse.ok();
    }
}
