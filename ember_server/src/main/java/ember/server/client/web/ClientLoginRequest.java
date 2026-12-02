package ember.server.client.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClientLoginRequest(
        @NotBlank @Size(max = 64) String username,
        @NotBlank @Size(max = 72) String password
) {
}
