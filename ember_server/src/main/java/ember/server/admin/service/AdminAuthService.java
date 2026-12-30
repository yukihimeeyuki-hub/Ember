package ember.server.admin.service;

import ember.server.admin.entity.AdminUser;
import ember.server.admin.repository.AdminUserRepository;
import ember.server.admin.web.ChangePasswordRequest;
import ember.server.admin.web.CurrentUserResponse;
import ember.server.admin.web.LoginResponse;
import ember.server.common.exception.BusinessException;
import ember.server.security.AdminPrincipal;
import ember.server.security.JwtService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

@Service
public class AdminAuthService {

    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final int maxLoginFailures;
    private final Duration lockDuration;

    public AdminAuthService(AdminUserRepository adminUserRepository,
                            PasswordEncoder passwordEncoder,
                            JwtService jwtService,
                            @Value("${app.security.max-login-failures:5}") int maxLoginFailures,
                            @Value("${app.security.lock-duration:15m}") Duration lockDuration) {
        this.adminUserRepository = adminUserRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.maxLoginFailures = Math.max(maxLoginFailures, 1);
        this.lockDuration = lockDuration;
    }

    @Transactional(noRollbackFor = BusinessException.class)
    public LoginResponse login(String username, String password) {
        AdminUser admin = adminUserRepository.findByUsername(username.trim())
                .orElseThrow(() -> new BusinessException(401, HttpStatus.UNAUTHORIZED, "用户名或密码错误"));
        Instant now = Instant.now();
        if (admin.getLockedUntil() != null && admin.getLockedUntil().isAfter(now)) {
            throw new BusinessException(423, HttpStatus.LOCKED, lockedMessage(admin.getLockedUntil(), now));
        }
        if (admin.getLockedUntil() != null) {
            admin.setLockedUntil(null);
            admin.setFailedLoginAttempts(0);
        }
        if (!passwordEncoder.matches(password, admin.getPasswordHash())) {
            int attempts = admin.getFailedLoginAttempts() + 1;
            if (attempts >= maxLoginFailures) {
                admin.setFailedLoginAttempts(0);
                admin.setLockedUntil(now.plus(lockDuration));
                adminUserRepository.save(admin);
                throw new BusinessException(423, HttpStatus.LOCKED,
                        "连续登录失败次数过多，账号已锁定 " + formatDuration(lockDuration));
            }
            admin.setFailedLoginAttempts(attempts);
            adminUserRepository.save(admin);
            throw new BusinessException(401, HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!"ENABLED".equals(admin.getStatus())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "账号已被禁用");
        }
        admin.setFailedLoginAttempts(0);
        admin.setLockedUntil(null);
        admin.setLastLoginAt(now);
        adminUserRepository.save(admin);
        return new LoginResponse(jwtService.issueAdmin(admin.getUsername(), admin.getTokenVersion()));
    }

    @Transactional
    public LoginResponse changePassword(AdminPrincipal principal, ChangePasswordRequest request) {
        AdminUser admin = adminUserRepository.findById(principal.id())
                .orElseThrow(() -> new BusinessException(401, HttpStatus.UNAUTHORIZED, "账号不存在"));
        if (!passwordEncoder.matches(request.oldPassword(), admin.getPasswordHash())) {
            throw new BusinessException("原密码不正确");
        }
        if (passwordEncoder.matches(request.newPassword(), admin.getPasswordHash())) {
            throw new BusinessException("新密码不能与原密码相同");
        }
        admin.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        admin.setFailedLoginAttempts(0);
        admin.setLockedUntil(null);
        admin.setTokenVersion(admin.getTokenVersion() + 1);
        adminUserRepository.save(admin);
        return new LoginResponse(jwtService.issueAdmin(admin.getUsername(), admin.getTokenVersion()));
    }

    @Transactional(readOnly = true)
    public CurrentUserResponse currentUser(AdminPrincipal principal) {
        return new CurrentUserResponse(
                principal.id(),
                principal.username(),
                principal.nickname(),
                principal.roles(),
                principal.permissions(),
                principal.subjectIds(),
                principal.isSuperAdmin()
        );
    }

    private String lockedMessage(Instant lockedUntil, Instant now) {
        Duration remaining = Duration.between(now, lockedUntil);
        long seconds = Math.max(remaining.getSeconds(), 1);
        String duration = seconds < 60 ? seconds + " 秒" : ((seconds + 59) / 60) + " 分钟";
        return "账号已锁定，请在 " + duration + " 后重试或联系管理员解锁";
    }

    private String formatDuration(Duration duration) {
        long minutes = duration.toMinutes();
        return minutes >= 1 ? minutes + " 分钟" : Math.max(duration.getSeconds(), 1) + " 秒";
    }
}
