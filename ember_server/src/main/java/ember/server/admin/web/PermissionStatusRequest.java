package ember.server.admin.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record PermissionStatusRequest(
        @NotBlank @Pattern(regexp = "ENABLED|DISABLED", message = "状态必须为 ENABLED 或 DISABLED") String status
) {
}
