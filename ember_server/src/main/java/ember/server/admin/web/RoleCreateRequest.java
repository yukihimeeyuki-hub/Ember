package ember.server.admin.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record RoleCreateRequest(
        @NotBlank @Pattern(
                regexp = "^[a-z][a-z0-9_]{1,31}$",
                message = "角色标识需以小写字母开头，仅含小写字母、数字、下划线，长度 2-32"
        ) String code,
        @NotBlank @Size(max = 64) String name,
        @Size(max = 255) String description,
        Set<Long> permissionIds
) {
}
