package ember.server.client.security;

import ember.server.client.repository.AppUserRepository;
import ember.server.client.web.AppPrincipal;
import ember.server.common.exception.BusinessException;
import ember.server.security.JwtService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.method.HandlerMethod;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * 客户端接口鉴权：校验 student 类型 token 并写入 {@link AppPrincipal}。
 */
@Component
public class ClientAuthInterceptor implements HandlerInterceptor {

    private final JwtService jwtService;
    private final AppUserRepository userRepository;

    public ClientAuthInterceptor(JwtService jwtService, AppUserRepository userRepository) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod()) || !(handler instanceof HandlerMethod)) {
            return true;
        }
        String path = request.getRequestURI();
        // 登录、注册、客户端更新清单无需 token
        if (path.startsWith("/api/client/auth/login")
                || path.startsWith("/api/client/auth/register")
                || path.matches("^/api/client/app/update/?$")) {
            return true;
        }
        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            throw unauthorized("未登录或登录已过期");
        }
        String username = jwtService.resolveTypedSubject(header.substring(7).trim(), JwtService.TYPE_STUDENT)
                .orElseThrow(() -> unauthorized("登录凭证无效或已过期"));
        var user = userRepository.findByUsername(username)
                .orElseThrow(() -> unauthorized("账号不存在"));
        if (!"ENABLED".equals(user.getStatus())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "账号已被禁用");
        }
        request.setAttribute(AppPrincipal.ATTRIBUTE, new AppPrincipal(user.getId(), user.getUsername(), user.getNickname()));
        return true;
    }

    private BusinessException unauthorized(String message) {
        return new BusinessException(401, HttpStatus.UNAUTHORIZED, message);
    }
}
