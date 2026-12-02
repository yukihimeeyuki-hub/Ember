package ember.server.audit.web;

import ember.server.audit.entity.AuditLog;

import java.time.Instant;

public record AuditLogResponse(
        Long id,
        Long adminId,
        String username,
        String method,
        String path,
        Integer statusCode,
        String clientIp,
        String userAgent,
        Instant createdAt
) {
    public static AuditLogResponse from(AuditLog log) {
        return new AuditLogResponse(log.getId(), log.getAdminId(), log.getUsername(),
                log.getMethod(), log.getPath(), log.getStatusCode(),
                log.getClientIp(), log.getUserAgent(), log.getCreatedAt());
    }
}
