package ember.server.system;

import java.time.Instant;

public record HealthResponse(
        String status,
        String application,
        String version,
        String env,
        Instant timestamp
) {
}
