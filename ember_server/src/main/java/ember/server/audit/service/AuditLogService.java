package ember.server.audit.service;

import ember.server.audit.entity.AuditLog;
import ember.server.audit.repository.AuditLogRepository;
import ember.server.audit.web.AuditLogResponse;
import ember.server.common.api.PageResult;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Locale;

@Service
public class AuditLogService {

    private final AuditLogRepository repository;

    public AuditLogService(AuditLogRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public PageResult<AuditLogResponse> list(String keyword, String method, Integer statusCode,
                                             Instant from, Instant to, int page, int size) {
        String normalizedKeyword = keyword == null ? "" : keyword.trim().toLowerCase(Locale.ROOT);
        String normalizedMethod = method == null ? "" : method.trim().toUpperCase(Locale.ROOT);
        Specification<AuditLog> specification = (root, query, builder) -> {
            var predicates = builder.conjunction();
            if (!normalizedKeyword.isEmpty()) {
                String pattern = "%" + normalizedKeyword + "%";
                predicates = builder.and(predicates, builder.or(
                        builder.like(builder.lower(root.get("username")), pattern),
                        builder.like(builder.lower(root.get("path")), pattern),
                        builder.like(builder.lower(root.get("clientIp")), pattern)
                ));
            }
            if (!normalizedMethod.isEmpty()) {
                predicates = builder.and(predicates, builder.equal(root.get("method"), normalizedMethod));
            }
            if (statusCode != null) {
                predicates = builder.and(predicates, builder.equal(root.get("statusCode"), statusCode));
            }
            if (from != null) {
                predicates = builder.and(predicates, builder.greaterThanOrEqualTo(root.get("createdAt"), from));
            }
            if (to != null) {
                predicates = builder.and(predicates, builder.lessThanOrEqualTo(root.get("createdAt"), to));
            }
            return predicates;
        };
        int pageSize = Math.min(Math.max(size, 1), 100);
        var result = repository.findAll(specification,
                PageRequest.of(Math.max(page - 1, 0), pageSize, Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PageResult<>(result.getContent().stream().map(AuditLogResponse::from).toList(), result.getTotalElements());
    }
}
