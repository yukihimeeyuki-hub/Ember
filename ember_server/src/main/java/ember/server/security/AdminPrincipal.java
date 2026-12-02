package ember.server.security;

import ember.server.common.exception.BusinessException;
import org.springframework.http.HttpStatus;

import java.util.Set;

/**
 * 当前登录管理员的身份信息，由 {@link AuthInterceptor} 放入请求属性。
 */
public record AdminPrincipal(
        Long id,
        String username,
        String nickname,
        Set<String> roles,
        Set<String> permissions
) {

    public static final String ATTRIBUTE = "currentAdmin";

    public void requirePermission(String permission) {
        if (!permissions.contains(permission)) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "无操作权限：" + permission);
        }
    }
}
