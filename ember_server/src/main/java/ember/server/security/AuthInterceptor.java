package ember.server.security;

import ember.server.admin.entity.AdminUser;
import ember.server.admin.repository.AdminUserRepository;
import ember.server.common.exception.BusinessException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 管理端接口鉴权：校验 Bearer Token 并把当前管理员写入请求属性。
 */
@Component
public class AuthInterceptor implements HandlerInterceptor {

    private final JwtService jwtService;
    private final AdminUserRepository adminUserRepository;

    public AuthInterceptor(JwtService jwtService, AdminUserRepository adminUserRepository) {
        this.jwtService = jwtService;
        this.adminUserRepository = adminUserRepository;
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
        String username = jwtService.resolveSubject(header.substring(7).trim())
                .orElseThrow(() -> unauthorized("登录凭证无效或已过期"));

        AdminUser admin = adminUserRepository.findByUsername(username)
                .orElseThrow(() -> unauthorized("账号不存在"));
        if (!"ENABLED".equals(admin.getStatus())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "账号已被禁用");
        }

        AdminPrincipal principal = new AdminPrincipal(
                admin.getId(),
                admin.getUsername(),
                Optional.ofNullable(admin.getNickname()).orElse(admin.getUsername()),
                admin.getRoles().stream().map(role -> role.getCode()).collect(Collectors.toSet()),
                admin.getRoles().stream()
                        .flatMap(role -> role.getPermissions().stream())
                        .map(permission -> permission.getCode())
                        .collect(Collectors.toSet())
        );
        request.setAttribute(AdminPrincipal.ATTRIBUTE, principal);
        return true;
    }

    private BusinessException unauthorized(String message) {
        return new BusinessException(401, HttpStatus.UNAUTHORIZED, message);
    }
}
