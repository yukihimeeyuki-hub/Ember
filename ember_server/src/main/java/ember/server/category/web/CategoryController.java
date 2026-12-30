package ember.server.category.web;

import ember.server.category.service.CategoryService;
import ember.server.common.api.ApiResponse;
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

import java.util.List;

@RestController
@RequestMapping("/api/categories")
public class CategoryController {

    private static final String PERMISSION = "category:manage";

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    public ApiResponse<List<CategoryResponse>> tree(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @RequestParam Long subjectId) {
        principal.requirePermission(PERMISSION);
        return ApiResponse.ok(categoryService.tree(subjectId, principal));
    }

    @PostMapping
    public ApiResponse<CategoryResponse> create(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @Valid @RequestBody CategoryRequest request) {
        principal.requirePermission(PERMISSION);
        return ApiResponse.ok(categoryService.create(request, principal));
    }

    @PutMapping("/{id}")
    public ApiResponse<CategoryResponse> update(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody CategoryRequest request) {
        principal.requirePermission(PERMISSION);
        return ApiResponse.ok(categoryService.update(id, request, principal));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id) {
        principal.requirePermission(PERMISSION);
        categoryService.delete(id, principal);
        return ApiResponse.ok();
    }
}
