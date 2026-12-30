package ember.server.security;

import ember.server.admin.entity.AdminUser;
import ember.server.admin.entity.Permission;
import ember.server.admin.entity.Role;
import ember.server.admin.repository.AdminUserRepository;
import ember.server.admin.repository.PermissionRepository;
import ember.server.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理端接口鉴权：校验 Bearer Token、token 版本并把当前管理员写入请求属性。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtService jwtService;
    private final AdminUserRepository adminUserRepository;
    private final PermissionRepository permissionRepository;

    public AuthInterceptor(JwtService jwtService, AdminUserRepository adminUserRepository,
                           PermissionRepository permissionRepository) {
        this.jwtService = jwtService;
        this.adminUserRepository = adminUserRepository;
        this.permissionRepository = permissionRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || !(handler instanceof HandlerMethod)) {
            return true;
        }
        String path = request.getRequestURI();
        if (path.startsWith("/api/auth/login") || path.startsWith("/api/health")) {
            return true;
        }

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw unauthorized("未登录或登录已过期");
        }
        JwtService.AdminToken token = jwtService.resolveAdminToken(header.substring(7).trim())
                .orElseThrow(() -> unauthorized("登录凭证无效或已过期"));

        AdminUser admin = adminUserRepository.findWithAccessByUsername(token.subject())
                .orElseThrow(() -> unauthorized("账号不存在"));
        if (!"ENABLED".equals(admin.getStatus())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "账号已被禁用");
        }
        if (admin.getTokenVersion() != token.tokenVersion()) {
            throw unauthorized("登录已失效，请重新登录");
        }

        Set<Role> enabledRoles = admin.getRoles().stream()
                .filter(role -> "ENABLED".equals(role.getStatus()))
                .collect(Collectors.toSet());
        boolean superAdmin = enabledRoles.stream()
                .anyMatch(role -> AdminPrincipal.SUPER_ADMIN_ROLE.equals(role.getCode()));
        Set<String> permissions = superAdmin
                ? permissionRepository.findByStatusOrderByModuleAscSortOrderAscIdAsc("ENABLED").stream()
                        .map(Permission::getCode)
                        .collect(Collectors.toSet())
                : enabledRoles.stream()
                        .flatMap(role -> role.getPermissions().stream())
                        .filter(permission -> "ENABLED".equals(permission.getStatus()))
                        .map(Permission::getCode)
                        .collect(Collectors.toSet());

        AdminPrincipal principal = new AdminPrincipal(
                admin.getId(),
                admin.getUsername(),
                Optional.ofNullable(admin.getNickname()).orElse(admin.getUsername()),
                enabledRoles.stream().map(Role::getCode).collect(Collectors.toSet()),
                permissions,
                admin.getSubjects().stream().map(subject -> subject.getId()).collect(Collectors.toSet()),
                superAdmin
        );
        request.setAttribute(AdminPrincipal.ATTRIBUTE, principal);
        return true;
    }

    private BusinessException unauthorized(String message) {
        return new BusinessException(401, HttpStatus.UNAUTHORIZED, message);
    }
}
