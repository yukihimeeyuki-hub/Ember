package ember.server.admin.web;

import java.util.Set;

public record CurrentUserResponse(
        Long id,
        String username,
        String nickname,
        Set<String> roles,
        Set<String> permissions,
        Set<Long> subjectIds,
        boolean superAdmin
) {
}
