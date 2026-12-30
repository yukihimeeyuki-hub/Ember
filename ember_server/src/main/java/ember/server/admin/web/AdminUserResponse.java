package ember.server.admin.web;

import ember.server.admin.entity.AdminUser;

import java.time.Instant;
import java.util.Set;

public record AdminUserResponse(
        Long id,
        String username,
        String nickname,
        String status,
        Set<String> roles,
        Set<Long> subjectIds,
        Instant lockedUntil,
        Instant lastLoginAt,
        Instant createdAt
) {
    public static AdminUserResponse from(AdminUser user) {
        return new AdminUserResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getStatus(),
                user.getRoles().stream().map(role -> role.getCode()).collect(java.util.stream.Collectors.toSet()),
                user.getSubjects().stream().map(subject -> subject.getId()).collect(java.util.stream.Collectors.toSet()),
                user.getLockedUntil(),
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }
}
