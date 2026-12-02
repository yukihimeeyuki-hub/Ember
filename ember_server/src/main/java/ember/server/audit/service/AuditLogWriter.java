package ember.server.audit.service;

import ember.server.audit.entity.AuditLog;
import ember.server.audit.repository.AuditLogRepository;
import ember.server.security.AdminPrincipal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditLogWriter {

    private final AuditLogRepository repository;

    public AuditLogWriter(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(AdminPrincipal admin, String method, String path, int statusCode,
                       String clientIp, String userAgent) {
        AuditLog log = new AuditLog();
        log.setAdminId(admin.id());
        log.setUsername(admin.username());
        log.setMethod(method);
        log.setPath(path);
        log.setStatusCode(statusCode);
        log.setClientIp(clientIp);
        log.setUserAgent(userAgent);
        repository.save(log);
    }
}
