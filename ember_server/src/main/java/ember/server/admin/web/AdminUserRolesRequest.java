package ember.server.admin.web;

import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record AdminUserRolesRequest(@NotEmpty Set<Long> roleIds) {
}
