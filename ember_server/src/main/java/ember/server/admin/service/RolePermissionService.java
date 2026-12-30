package ember.server.admin.service;

import ember.server.admin.entity.AdminUser;
import ember.server.admin.entity.Permission;
import ember.server.admin.entity.Role;
import ember.server.admin.repository.AdminUserRepository;
import ember.server.admin.repository.PermissionRepository;
import ember.server.admin.repository.RoleRepository;
import ember.server.admin.web.PermissionRequest;
import ember.server.admin.web.RoleCreateRequest;
import ember.server.admin.web.RolePermissionsRequest;
import ember.server.admin.web.RoleResponse;
import ember.server.admin.web.RoleUpdateRequest;
import ember.server.common.exception.BusinessException;
import ember.server.common.exception.ResourceNotFoundException;
import ember.server.security.AdminPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class RolePermissionService {

    private static final String SUPER_ADMIN = AdminPrincipal.SUPER_ADMIN_ROLE;

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final AdminUserRepository userRepository;

    public RolePermissionService(RoleRepository roleRepository, PermissionRepository permissionRepository,
                                 AdminUserRepository userRepository) {
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> roles() {
        return roleRepository.findAllByOrderByIdAsc().stream()
                .map(RoleResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<RoleResponse.PermissionItem> permissions() {
        return permissionRepository.findAllByOrderByModuleAscSortOrderAscIdAsc().stream()
                .map(RoleResponse.PermissionItem::from)
                .toList();
    }

    @Transactional
    public RoleResponse createRole(RoleCreateRequest request, AdminPrincipal actor) {
        String code = normalizeCode(request.code());
        if (roleRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException("角色标识已存在：" + code);
        }
        Set<Permission> permissions = resolvePermissions(request.permissionIds(), actor);
        Role role = new Role();
        role.setCode(code);
        role.setName(request.name().trim());
        role.setDescription(trimToNull(request.description()));
        role.setPermissions(permissions);
        return RoleResponse.from(roleRepository.save(role));
    }

    @Transactional
    public RoleResponse updateRole(Long id, RoleUpdateRequest request, AdminPrincipal actor) {
        Role role = findRole(id);
        requireManageableRole(role, actor);
        String code = normalizeCode(request.code());
        if (SUPER_ADMIN.equals(role.getCode()) && !SUPER_ADMIN.equals(code)) {
            throw new BusinessException("超级管理员角色标识不可修改");
        }
        if (!role.getCode().equalsIgnoreCase(code) && roleRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException("角色标识已存在：" + code);
        }
        role.setCode(code);
        role.setName(request.name().trim());
        role.setDescription(trimToNull(request.description()));
        return RoleResponse.from(roleRepository.save(role));
    }

    @Transactional
    public RoleResponse updateRoleStatus(Long id, String status, AdminPrincipal actor) {
        Role role = findRole(id);
        requireManageableRole(role, actor);
        if (SUPER_ADMIN.equals(role.getCode()) && "DISABLED".equals(status)) {
            throw new BusinessException("超级管理员角色不可停用");
        }
        if (!role.getStatus().equals(status)) {
            role.setStatus(status);
            roleRepository.save(role);
            revokeRoleTokens(role);
        }
        return RoleResponse.from(role);
    }

    @Transactional
    public void deleteRole(Long id, AdminPrincipal actor) {
        Role role = findRole(id);
        requireManageableRole(role, actor);
        if (SUPER_ADMIN.equals(role.getCode())) {
            throw new BusinessException("超级管理员角色不可删除");
        }
        if (userRepository.existsByRoles_Id(id)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "该角色仍被管理员使用，请先解除分配");
        }
        role.getPermissions().clear();
        roleRepository.save(role);
        roleRepository.delete(role);
    }

    @Transactional
    public RoleResponse updateRolePermissions(Long roleId, RolePermissionsRequest request, AdminPrincipal actor) {
        Role role = findRole(roleId);
        if (SUPER_ADMIN.equals(role.getCode())) {
            throw new BusinessException("超级管理员权限不可通过此接口修改");
        }
        requireManageableRole(role, actor);
        Set<Permission> permissions = resolvePermissions(request.permissionIds(), actor);
        role.setPermissions(permissions);
        roleRepository.save(role);
        revokeRoleTokens(role);
        return RoleResponse.from(role);
    }

    @Transactional
    public RoleResponse.PermissionItem createPermission(PermissionRequest request) {
        String code = normalizePermissionCode(request.code());
        if (permissionRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException("权限标识已存在：" + code);
        }
        Permission permission = new Permission();
        permission.setCode(code);
        applyPermission(permission, request);
        permission.setStatus("ENABLED");
        return RoleResponse.PermissionItem.from(permissionRepository.save(permission));
    }

    @Transactional
    public RoleResponse.PermissionItem updatePermission(Long id, PermissionRequest request, AdminPrincipal actor) {
        Permission permission = findPermission(id);
        requireManageablePermission(permission, actor);
        String code = normalizePermissionCode(request.code());
        if (!permission.getCode().equalsIgnoreCase(code) && permissionRepository.existsByCodeIgnoreCase(code)) {
            throw new BusinessException("权限标识已存在：" + code);
        }
        permission.setCode(code);
        applyPermission(permission, request);
        return RoleResponse.PermissionItem.from(permissionRepository.save(permission));
    }

    @Transactional
    public RoleResponse.PermissionItem updatePermissionStatus(Long id, String status, AdminPrincipal actor) {
        Permission permission = findPermission(id);
        requireManageablePermission(permission, actor);
        permission.setStatus(status);
        return RoleResponse.PermissionItem.from(permissionRepository.save(permission));
    }

    @Transactional
    public void deletePermission(Long id, AdminPrincipal actor) {
        Permission permission = findPermission(id);
        requireManageablePermission(permission, actor);
        for (Role role : roleRepository.findAll()) {
            if (role.getPermissions().remove(permission)) {
                roleRepository.save(role);
            }
        }
        permissionRepository.delete(permission);
    }

    private Role findRole(Long id) {
        return roleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("角色不存在：" + id));
    }

    private Permission findPermission(Long id) {
        return permissionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("权限不存在：" + id));
    }

    private Set<Permission> resolvePermissions(Set<Long> permissionIds, AdminPrincipal actor) {
        if (permissionIds == null || permissionIds.isEmpty()) {
            return new HashSet<>();
        }
        List<Permission> permissions = permissionRepository.findAllById(permissionIds);
        if (permissions.size() != permissionIds.size()) {
            throw new BusinessException("包含不存在的权限标识");
        }
        if (!actor.isSuperAdmin()) {
            boolean elevated = permissions.stream()
                    .map(Permission::getCode)
                    .anyMatch(code -> !actor.permissions().contains(code));
            if (elevated) {
                throw new BusinessException(403, HttpStatus.FORBIDDEN, "不能分配超出自身权限范围的权限");
            }
        }
        return new HashSet<>(permissions);
    }

    private void requireManageableRole(Role role, AdminPrincipal actor) {
        if (actor.isSuperAdmin()) {
            return;
        }
        if (SUPER_ADMIN.equals(role.getCode())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "只有超级管理员可以管理超级管理员角色");
        }
        boolean elevated = role.getPermissions().stream()
                .map(Permission::getCode)
                .anyMatch(code -> !actor.permissions().contains(code));
        if (elevated) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权管理权限高于自身的角色");
        }
    }

    private void requireManageablePermission(Permission permission, AdminPrincipal actor) {
        if (!actor.isSuperAdmin() && !actor.permissions().contains(permission.getCode())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权管理超出自身权限范围的权限点");
        }
    }

    private void revokeRoleTokens(Role role) {
        List<AdminUser> users = userRepository.findByRoles_Id(role.getId());
        for (AdminUser user : users) {
            user.setTokenVersion(user.getTokenVersion() + 1);
        }
        userRepository.saveAll(users);
    }

    private void applyPermission(Permission permission, PermissionRequest request) {
        permission.setName(request.name().trim());
        permission.setModule(request.module().trim());
        permission.setType(request.type());
        permission.setDescription(trimToNull(request.description()));
        permission.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
    }

    private String normalizeCode(String code) {
        return code.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizePermissionCode(String code) {
        return code.trim().toLowerCase(Locale.ROOT);
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
