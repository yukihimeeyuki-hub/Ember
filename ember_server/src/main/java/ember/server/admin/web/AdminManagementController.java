package ember.server.admin.web;

import ember.server.admin.service.AdminManagementService;
import ember.server.admin.service.RolePermissionService;
import ember.server.common.api.ApiResponse;
import ember.server.common.api.PageResult;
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
@RequestMapping("/api/admin")
public class AdminManagementController {

    private final AdminManagementService service;
    private final RolePermissionService rolePermissionService;

    public AdminManagementController(AdminManagementService service, RolePermissionService rolePermissionService) {
        this.service = service;
        this.rolePermissionService = rolePermissionService;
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

    @PutMapping("/users/{id}/subjects")
    public ApiResponse<AdminUserResponse> updateUserSubjects(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody AdminUserSubjectsRequest request) {
        principal.requirePermission("user:manage");
        return ApiResponse.ok(service.updateUserSubjects(id, request.subjectIds(), principal));
    }

    @PostMapping("/users/{id}/unlock")
    public ApiResponse<AdminUserResponse> unlockUser(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id) {
        principal.requirePermission("user:manage");
        return ApiResponse.ok(service.unlockUser(id, principal));
    }

    @PostMapping("/users/{id}/force-logout")
    public ApiResponse<Void> forceLogout(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id) {
        principal.requirePermission("user:manage");
        service.forceLogout(id, principal);
        return ApiResponse.ok();
    }

    @GetMapping("/roles")
    public ApiResponse<List<RoleResponse>> roles(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal) {
        principal.requireAnyPermission("role:manage", "user:manage");
        return ApiResponse.ok(rolePermissionService.roles());
    }

    @PostMapping("/roles")
    public ApiResponse<RoleResponse> createRole(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @Valid @RequestBody RoleCreateRequest request) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(rolePermissionService.createRole(request, principal));
    }

    @PutMapping("/roles/{id}")
    public ApiResponse<RoleResponse> updateRole(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody RoleUpdateRequest request) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(rolePermissionService.updateRole(id, request, principal));
    }

    @PutMapping("/roles/{id}/status")
    public ApiResponse<RoleResponse> updateRoleStatus(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody RoleStatusRequest request) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(rolePermissionService.updateRoleStatus(id, request.status(), principal));
    }

    @DeleteMapping("/roles/{id}")
    public ApiResponse<Void> deleteRole(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id) {
        principal.requirePermission("role:manage");
        rolePermissionService.deleteRole(id, principal);
        return ApiResponse.ok();
    }

    @PutMapping("/roles/{id}/permissions")
    public ApiResponse<RoleResponse> updateRolePermissions(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody RolePermissionsRequest request) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(rolePermissionService.updateRolePermissions(id, request, principal));
    }

    @GetMapping("/permissions")
    public ApiResponse<List<RoleResponse.PermissionItem>> permissions(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(rolePermissionService.permissions());
    }

    @PostMapping("/permissions")
    public ApiResponse<RoleResponse.PermissionItem> createPermission(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @Valid @RequestBody PermissionRequest request) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(rolePermissionService.createPermission(request));
    }

    @PutMapping("/permissions/{id}")
    public ApiResponse<RoleResponse.PermissionItem> updatePermission(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody PermissionRequest request) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(rolePermissionService.updatePermission(id, request, principal));
    }

    @PutMapping("/permissions/{id}/status")
    public ApiResponse<RoleResponse.PermissionItem> updatePermissionStatus(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id,
            @Valid @RequestBody PermissionStatusRequest request) {
        principal.requirePermission("role:manage");
        return ApiResponse.ok(rolePermissionService.updatePermissionStatus(id, request.status(), principal));
    }

    @DeleteMapping("/permissions/{id}")
    public ApiResponse<Void> deletePermission(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @PathVariable Long id) {
        principal.requirePermission("role:manage");
        rolePermissionService.deletePermission(id, principal);
        return ApiResponse.ok();
    }
}
