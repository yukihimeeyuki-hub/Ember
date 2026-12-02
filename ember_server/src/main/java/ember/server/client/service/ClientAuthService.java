package ember.server.client.service;

import ember.server.client.entity.AppUser;
import ember.server.client.repository.AppUserRepository;
import ember.server.client.web.AppPrincipal;
import ember.server.client.web.ClientLoginRequest;
import ember.server.client.web.ClientRegisterRequest;
import ember.server.client.web.ClientTokenResponse;
import ember.server.client.web.ClientUserResponse;
import ember.server.common.exception.BusinessException;
import ember.server.security.JwtService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClientAuthService {

    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public ClientAuthService(AppUserRepository userRepository, PasswordEncoder passwordEncoder,
                             JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public ClientTokenResponse register(ClientRegisterRequest request) {
        String username = request.username().trim();
        if (userRepository.findByUsername(username).isPresent()) {
            throw new BusinessException(409, HttpStatus.CONFLICT, "用户名已被占用：" + username);
        }
        AppUser user = new AppUser();
        user.setUsername(username);
        user.setNickname(request.nickname() == null || request.nickname().isBlank()
                ? username : request.nickname().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        AppUser saved = userRepository.save(user);
        return token(saved);
    }

    @Transactional(readOnly = true)
    public ClientTokenResponse login(ClientLoginRequest request) {
        AppUser user = userRepository.findByUsername(request.username().trim())
                .orElseThrow(() -> new BusinessException(401, HttpStatus.UNAUTHORIZED, "用户名或密码错误"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BusinessException(401, HttpStatus.UNAUTHORIZED, "用户名或密码错误");
        }
        if (!"ENABLED".equals(user.getStatus())) {
            throw new BusinessException(403, HttpStatus.FORBIDDEN, "账号已被禁用");
        }
        return token(user);
    }

    public ClientUserResponse currentUser(AppPrincipal principal) {
        return new ClientUserResponse(principal.id(), principal.username(), principal.nickname());
    }

    private ClientTokenResponse token(AppUser user) {
        return new ClientTokenResponse(
                jwtService.issue(user.getUsername(), JwtService.TYPE_STUDENT),
                user.getId(),
                user.getUsername(),
                user.getNickname()
        );
    }
}
