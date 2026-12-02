package ember.server.admin.web;

import ember.server.admin.service.AdminManagementService;
import ember.server.common.api.ApiResponse;
import ember.server.common.api.PageResult;
import ember.server.security.AdminPrincipal;
import jakarta.validation.Valid;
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
@RequestMapping("/api/admin")
public class AdminManagementController {

    private final AdminManagementService service;

    public AdminManagementController(AdminManagementService service) {
        this.service = service;
    }

    @GetMapping("/users")
    public ApiResponse<PageResult<AdminUserResponse>> users(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size) {
        principal.requirePermission("user:view");
        return ApiResponse.ok(service.users(keyword, page, size));
    }

    @PostMapping("/users")
    public ApiResponse<AdminUserResponse> createUser(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @Valid @RequestBody AdminUserRequest request) {
        principal.requirePermission("user:manage");
            return ApiResponse.ok(service.createUser(request, principal));
    }

    @PutMapping("/users/{id}/status")
    public ApiResponse<AdminUserResponse> updateStatus(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody AdminUserStatusRequest request) {
        principal.requirePermission("user:manage");
        return ApiResponse.ok(service.updateStatus(id, request.status(), principal));
    }

    @PutMapping("/users/{id}/roles")
    public ApiResponse<AdminUserResponse> updateUserRoles(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody AdminUserRolesRequest request) {
        principal.requirePermission("user:manage");
        return ApiResponse.ok(service.updateUserRoles(id, request.roleIds(), principal));
    }

    @PutMapping("/users/{id}/password")
    public ApiResponse<Void> resetPassword(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody PasswordResetRequest request) {
        principal.requirePermission("user:manage");
        service.resetPassword(id, request.password(), principal);
        return ApiResponse.ok();
    }

    @GetMapping("/roles")
    public ApiResponse<List<RoleResponse>> roles(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(service.roles());
    }

    @GetMapping("/permissions")
    public ApiResponse<List<RoleResponse.PermissionItem>> permissions(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(service.permissions());
    }

    @PutMapping("/roles/{id}/permissions")
    public ApiResponse<RoleResponse> updateRolePermissions(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody RolePermissionsRequest request) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(service.updateRolePermissions(id, request));
    }
}
