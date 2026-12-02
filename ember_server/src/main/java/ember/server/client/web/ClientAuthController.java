package ember.server.client.web;

import ember.server.client.service.ClientAuthService;
import ember.server.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/client/auth")
public class ClientAuthController {

    private final ClientAuthService authService;

    public ClientAuthController(ClientAuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<ClientTokenResponse> register(@Valid @RequestBody ClientRegisterRequest request) {
        return ApiResponse.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<ClientTokenResponse> login(@Valid @RequestBody ClientLoginRequest request) {
        return ApiResponse.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ApiResponse<ClientUserResponse> me(@RequestAttribute(AppPrincipal.ATTRIBUTE) AppPrincipal principal) {
        return ApiResponse.ok(authService.currentUser(principal));
    }
}
