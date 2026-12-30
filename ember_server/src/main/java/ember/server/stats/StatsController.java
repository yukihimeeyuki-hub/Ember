package ember.server.stats;

import ember.server.common.api.ApiResponse;
import ember.server.security.AdminPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/stats")
public class StatsController {

    private final StatsService statsService;

    public StatsController(StatsService statsService) {
        this.statsService = statsService;
    }

    @GetMapping("/overview")
    public ApiResponse<StatsOverviewResponse> overview(
            @RequestAttribute(AdminPrincipal.ATTRIBUTE) AdminPrincipal principal) {
        principal.requirePermission("analytics:view");
        return ApiResponse.ok(statsService.overview(principal));
    }
}
