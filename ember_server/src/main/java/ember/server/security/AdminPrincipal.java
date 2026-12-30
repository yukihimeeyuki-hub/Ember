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
        Set<String> permissions,
        Set<Long> subjectIds,
        boolean superAdmin
) {

    public static final String ATTRIBUTE = "currentAdmin";
    public static final String SUPER_ADMIN_ROLE = "super_admin";

    public boolean isSuperAdmin() {
        return superAdmin || roles.contains(SUPER_ADMIN_ROLE);
    }

    public boolean hasPermission(String permission) {
        return isSuperAdmin() || permissions.contains(permission);
    }

    public void requirePermission(String permission) {
        if (!hasPermission(permission)) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "无操作权限：" + permission);
        }
    }

    public void requireAnyPermission(String... required) {
        if (isSuperAdmin()) {
            return;
        }
        for (String permission : required) {
            if (permissions.contains(permission)) {
                return;
            }
        }
        throw new BusinessException(403, HttpStatus.FORBIDDEN, "无操作权限：" + String.join(" / ", required));
    }

    public boolean canAccessSubject(Long subjectId) {
        return isSuperAdmin() || (subjectId != null && subjectIds.contains(subjectId));
    }

    public void requireSubjectAccess(Long subjectId) {
        if (!canAccessSubject(subjectId)) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "无权访问该科目");
        }
    }
}
