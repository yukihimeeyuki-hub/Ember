package ember.server.client.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ClientRegisterRequest(
        @NotBlank @Pattern(regexp = "^[a-zA-Z0-9_-]{3,32}$", message = "用户名需为 3-32 位字母、数字、下划线或连字符")
        String username,
        @NotBlank @Size(min = 8, max = 72, message = "密码长度需为 8-72 个字符") String password,
        @Size(max = 64) String nickname
) {
}
