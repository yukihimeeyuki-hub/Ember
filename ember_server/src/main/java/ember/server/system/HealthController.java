package ember.server.system;

import ember.server.common.api.ApiResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;

@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final Environment environment;
    private final String applicationName;
    private final String version;

    public HealthController(Environment environment,
                            @Value("${spring.application.name:ember_server}") String applicationName,
                            @Value("${app.version:0.0.1-SNAPSHOT}") String version) {
        this.environment = environment;
        this.applicationName = applicationName;
        this.version = version;
    }

    @GetMapping
    public ApiResponse<HealthResponse> health() {
        return ApiResponse.ok(new HealthResponse("UP", applicationName, version, currentEnv(), Instant.now()));
    }

    private String currentEnv() {
        var active = environment.getActiveProfiles();
        if (active.length > 0) {
            return String.join(",", active);
        }
        var defaults = environment.getDefaultProfiles();
        return defaults.length > 0 ? String.join(",", defaults) : "default";
    }
}
