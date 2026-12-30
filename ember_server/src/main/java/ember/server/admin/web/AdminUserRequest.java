package ember.server.admin.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

import java.util.Set;

public record AdminUserRequest(
        @NotBlank @Size(max = 64) String username,
        @NotBlank @Size(min = 12, max = 72) String password,
        @Size(max = 64) String nickname,
        @NotEmpty Set<Long> roleIds,
        Set<Long> subjectIds
) {
}
