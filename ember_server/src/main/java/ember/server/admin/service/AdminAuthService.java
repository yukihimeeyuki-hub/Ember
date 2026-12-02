package ember.server.admin.service;

import ember.server.admin.entity.AdminUser;
import ember.server.admin.repository.AdminUserRepository;
import ember.server.admin.web.CurrentUserResponse;
import ember.server.admin.web.LoginResponse;
import ember.server.common.exception.BusinessException;
import ember.server.security.AdminPrincipal;
import ember.server.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AdminAuthService {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AdminAuthService(AdminUserRepository adminUserRepository,
                            PasswordEncoder passwordEncoder,
                            JwtService jwtService) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(String username, String password) {
        AdminUser admin = adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new BusinessException(401, HttpStatus.UNAUTHORIZED, "用户名或密码错误"));
        if (!passwordEncoder.matches(password, admin.getPasswordHash())) {
            throw new BusinessException(401, HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!"ENABLED".equals(admin.getStatus())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "账号已被禁用");
        }
        return new LoginResponse(jwtService.issue(admin.getUsername()));
    }

    public CurrentUserResponse currentUser(AdminPrincipal principal) {
        return new CurrentUserResponse(
                principal.id(),
                principal.username(),
                principal.nickname(),
                principal.roles(),
                principal.permissions()
        );
    }
}
