package ember.server.admin.web;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PermissionRequest(
        @NotBlank @Size(max = 64) @Pattern(
                regexp = "^[a-z][a-z0-9_-]*(:[a-z][a-z0-9_-]*)+$",
                message = "权限标识格式应为 module:action，仅含小写字母、数字、下划线、连字符"
        ) String code,
        @NotBlank @Size(max = 64) String name,
        @NotBlank @Size(max = 32) String module,
        @NotBlank @Pattern(regexp = "MENU|BUTTON|API", message = "权限类型必须为 MENU、BUTTON 或 API") String type,
        @Size(max = 255) String description,
        @Min(0) @Max(9999) Integer sortOrder
) {
}
