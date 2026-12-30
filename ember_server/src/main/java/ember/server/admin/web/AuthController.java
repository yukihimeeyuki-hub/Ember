package ember.server.admin.web;

import ember.server.admin.service.AdminAuthService;
import ember.server.common.api.ApiResponse;
import ember.server.security.AdminPrincipal;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AdminAuthService adminAuthService;

    public AuthController(AdminAuthService adminAuthService) {
        this.adminAuthService = adminAuthService;
    }

    @PostMapping("/login")
    public ApiResponse<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok(adminAuthService.login(request.username(), request.password()));
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserResponse> me(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal) {
        return ApiResponse.ok(adminAuthService.currentUser(principal));
    }

    @PutMapping("/password")
    public ApiResponse<LoginResponse> changePassword(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @Valid @RequestBody ChangePasswordRequest request) {
        return ApiResponse.ok(adminAuthService.changePassword(principal, request));
    }
}
