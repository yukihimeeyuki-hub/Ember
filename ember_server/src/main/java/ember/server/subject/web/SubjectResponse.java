package ember.server.subject.web;

import ember.server.subject.entity.Subject;

import java.time.Instant;

public record SubjectResponse(
        Long id,
        String name,
        String language,
        String status,
        Integer sortOrder,
        String description,
        Instant createdAt,
        Instant updatedAt
) {

    public static SubjectResponse from(Subject subject) {
        return new SubjectResponse(
                subject.getId(),
                subject.getName(),
                subject.getLanguage(),
                subject.getStatus(),
                subject.getSortOrder(),
                subject.getDescription(),
                subject.getCreatedAt(),
                subject.getUpdatedAt()
        );
    }
}
