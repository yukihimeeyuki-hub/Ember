package ember.server.review.web;

import ember.server.common.api.ApiResponse;
import ember.server.review.service.ReviewConfigService;
import ember.server.security.AdminPrincipal;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/review-config")
public class AdminReviewConfigController {

    private static final String PERMISSION = "system:manage";

    private final ReviewConfigService configService;

    public AdminReviewConfigController(ReviewConfigService configService) {
        this.configService = configService;
    }

    @GetMapping
    public ApiResponse<ReviewConfigResponse> get(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal) {
        principal.requirePermission(PERMISSION);
        return ApiResponse.ok(configService.response());
    }

    @PutMapping
    public ApiResponse<ReviewConfigResponse> update(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal,
            @Valid @RequestBody ReviewConfigRequest request) {
        principal.requirePermission(PERMISSION);
        return ApiResponse.ok(configService.update(request));
    }
}
