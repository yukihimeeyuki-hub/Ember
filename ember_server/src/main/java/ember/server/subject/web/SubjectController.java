package ember.server.subject.web;

import ember.server.common.api.ApiResponse;
import ember.server.common.api.PageResult;
import ember.server.security.AdminPrincipal;
import ember.server.subject.service.SubjectService;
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
@RequestMapping("/api/subjects")
public class SubjectController {

    private static final String PERMISSION = "subject:manage";

    private final SubjectService subjectService;

    public SubjectController(SubjectService subjectService) {
        this.subjectService = subjectService;
    }

    @GetMapping
    public ApiResponse<PageResult<SubjectResponse>> list(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        return ApiResponse.ok(subjectService.list(keyword, page, size, principal));
    }

    @PostMapping
    public ApiResponse<SubjectResponse> create(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @Valid @RequestBody SubjectRequest request) {
        principal.requirePermission(PERMISSION);
        return ApiResponse.ok(subjectService.create(request, principal));
    }

    @PutMapping("/{id}")
    public ApiResponse<SubjectResponse> update(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody SubjectRequest request) {
        principal.requirePermission(PERMISSION);
        return ApiResponse.ok(subjectService.update(id, request, principal));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id) {
        principal.requirePermission(PERMISSION);
        subjectService.delete(id, principal);
        return ApiResponse.ok();
    }
}
