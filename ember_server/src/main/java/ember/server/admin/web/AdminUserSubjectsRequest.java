package ember.server.admin.web;

import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record AdminUserSubjectsRequest(@NotNull Set<Long> subjectIds) {
}
