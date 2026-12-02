package ember.server.audit.web;

import ember.server.audit.service.AuditLogWriter;
import ember.server.security.AdminPrincipal;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

import java.util.Set;

@Component
public class AuditLogInterceptor implements HandlerInterceptor {

    private static final Set<String> WRITE_METHODS = Set.of("POST", "PUT", "PATCH", "DELETE");
    private static final int MAX_USER_AGENT_LENGTH = 500;

    private final AuditLogWriter writer;

    public AuditLogInterceptor(AuditLogWriter writer) {
        this.writer = writer;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response,
                                Object handler, Exception exception) {
        if (!WRITE_METHODS.contains(request.getMethod())) {
            return;
        }
        Object principal = request.getAttribute(AdminPrincipal.ATTRIBUTE);
        if (!(principal instanceof AdminPrincipal admin)) {
            return;
        }
        String userAgent = request.getHeader("User-Agent");
        if (userAgent != null && userAgent.length() > MAX_USER_AGENT_LENGTH) {
            userAgent = userAgent.substring(0, MAX_USER_AGENT_LENGTH);
        }
        writer.record(admin, request.getMethod(), request.getRequestURI(), response.getStatus(),
                request.getRemoteAddr(), userAgent);
    }
}
