package ember.server.admin.web;

import jakarta.validation.constraints.NotNull;

import java.util.Set;

public record RolePermissionsRequest(@NotNull Set<Long> permissionIds) {
}
