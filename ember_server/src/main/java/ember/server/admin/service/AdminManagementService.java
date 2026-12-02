package ember.server.admin.service;

import ember.server.admin.entity.AdminUser;
import ember.server.admin.entity.Permission;
import ember.server.admin.entity.Role;
import ember.server.admin.repository.AdminUserRepository;
import ember.server.admin.repository.PermissionRepository;
import ember.server.admin.repository.RoleRepository;
import ember.server.admin.web.AdminUserRequest;
import ember.server.admin.web.AdminUserResponse;
import ember.server.admin.web.RolePermissionsRequest;
import ember.server.admin.web.RoleResponse;
import ember.server.common.api.PageResult;
import ember.server.common.exception.BusinessException;
import ember.server.common.exception.ResourceNotFoundException;
import ember.server.security.AdminPrincipal;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class AdminManagementService {

    private final AdminUserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminManagementService(AdminUserRepository userRepository, RoleRepository roleRepository,
                                  PermissionRepository permissionRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.permissionRepository = permissionRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public PageResult<AdminUserResponse> users(String keyword, int page, int size) {
        List<AdminUser> all = userRepository.findAll();
        String normalized = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        List<AdminUser> filtered = all.stream()
                .filter(user -> normalized.isEmpty()
                        || user.getUsername().toLowerCase(Locale.ROOT).contains(normalized)
                        || (user.getNickname() != null && user.getNickname().toLowerCase(Locale.ROOT).contains(normalized)))
                .toList();
        int pageSize = Math.min(Math.max(size, 1), 100);
        int from = Math.min(Math.max(page - 1, 0) * pageSize, filtered.size());
        int to = Math.min(from + pageSize, filtered.size());
        return new PageResult<>(filtered.subList(from, to).stream().map(AdminUserResponse::from).toList(), filtered.size());
    }

    @Transactional
    public AdminUserResponse createUser(AdminUserRequest request, AdminPrincipal actor) {
        String username = request.username().trim();
        if (userRepository.findByUsername(username).isPresent()) {
            throw new BusinessException("用户名已存在：" + username);
        }
        AdminUser user = new AdminUser();
        user.setUsername(username);
        user.setNickname(request.nickname() == null ? null : request.nickname().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        Set<Role> roles = resolveRoles(request.roleIds());
        requireSuperAdminAssignment(roles, actor);
        user.setRoles(roles);
        return AdminUserResponse.from(userRepository.save(user));
    }

    @Transactional
    public AdminUserResponse updateStatus(Long id, String status, AdminPrincipal actor) {
        AdminUser user = findUser(id);
        if ("DISABLED".equals(status) && user.getId().equals(actor.id())) {
            throw new BusinessException("不能停用当前登录账号");
        }
        if ("DISABLED".equals(status) && hasSuperAdmin(user) && !actor.roles().contains("super_admin")) {
            throw new BusinessException("只有超级管理员可以停用超级管理员账号");
        }
        if ("DISABLED".equals(status) && hasSuperAdmin(user) && isLastEnabledSuperAdmin(user)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "不能停用最后一个启用状态的超级管理员");
        }
        user.setStatus(status);
        return AdminUserResponse.from(userRepository.save(user));
    }

    @Transactional
    public AdminUserResponse updateUserRoles(Long id, Set<Long> roleIds, AdminPrincipal actor) {
        AdminUser user = findUser(id);
        Set<Role> roles = resolveRoles(roleIds);
        requireSuperAdminAssignment(roles, actor);
        if (hasSuperAdmin(user) && !actor.roles().contains("super_admin")) {
            throw new BusinessException("只有超级管理员可以修改超级管理员账号角色");
        }
        if (user.getId().equals(actor.id()) && roles.stream().noneMatch(role -> "super_admin".equals(role.getCode()))) {
            throw new BusinessException("不能移除当前账号的超级管理员角色");
        }
        if ("ENABLED".equals(user.getStatus()) && hasSuperAdmin(user)
                && roles.stream().noneMatch(role -> "super_admin".equals(role.getCode()))
                && isLastEnabledSuperAdmin(user)) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "不能移除最后一个启用状态管理员的超级管理员角色");
        }
        user.setRoles(roles);
        return AdminUserResponse.from(userRepository.save(user));
    }

    @Transactional
    public void resetPassword(Long id, String password, AdminPrincipal actor) {
        AdminUser user = findUser(id);
        if (user.getId().equals(actor.id())) {
            throw new BusinessException("请通过个人安全设置修改自己的密码");
        }
        if (hasSuperAdmin(user) && !actor.roles().contains("super_admin")) {
            throw new BusinessException("只有超级管理员可以重置超级管理员密码");
        }
        user.setPasswordHash(passwordEncoder.encode(password));
    }

    @Transactional(readOnly = true)
    public List<RoleResponse> roles() {
        return roleRepository.findAll().stream().map(RoleResponse::from).toList();
    }

    @Transactional(readOnly = true)
    public List<RoleResponse.PermissionItem> permissions() {
        return permissionRepository.findAll().stream()
                .map(RoleResponse.PermissionItem::from)
                .toList();
    }

    @Transactional
    public RoleResponse updateRolePermissions(Long roleId, RolePermissionsRequest request) {
        Role role = roleRepository.findById(roleId)
                .orElseThrow(() -> new ResourceNotFoundException("角色不存在：" + roleId));
        if ("super_admin".equals(role.getCode())) {
            throw new BusinessException("超级管理员权限不可通过此接口修改");
        }
        List<Permission> permissions = permissionRepository.findAllById(request.permissionIds());
        if (permissions.size() != request.permissionIds().size()) {
            throw new BusinessException("包含不存在的权限标识");
        }
        role.setPermissions(new HashSet<>(permissions));
        return RoleResponse.from(roleRepository.save(role));
    }

    private AdminUser findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("管理员不存在：" + id));
    }

    private Set<Role> resolveRoles(Set<Long> roleIds) {
        List<Role> roles = roleRepository.findAllById(roleIds);
        if (roles.size() != roleIds.size()) {
            throw new BusinessException("包含不存在的角色");
        }
        if (roles.stream().anyMatch(role -> !"ENABLED".equals(role.getStatus()))) {
            throw new BusinessException("不能分配已停用的角色");
        }
        return new HashSet<>(roles);
    }

    private boolean hasSuperAdmin(AdminUser user) {
        return user.getRoles().stream().anyMatch(role -> "super_admin".equals(role.getCode()));
    }

    private void requireSuperAdminAssignment(Set<Role> roles, AdminPrincipal actor) {
        if (roles.stream().anyMatch(role -> "super_admin".equals(role.getCode()))
                && !actor.roles().contains("super_admin")) {
            throw new BusinessException("只有超级管理员可以分配超级管理员角色");
        }
    }

    private boolean isLastEnabledSuperAdmin(AdminUser excluded) {
        return userRepository.findAll().stream()
                .filter(user -> !user.getId().equals(excluded.getId()))
                .noneMatch(user -> "ENABLED".equals(user.getStatus()) && hasSuperAdmin(user));
    }
}
