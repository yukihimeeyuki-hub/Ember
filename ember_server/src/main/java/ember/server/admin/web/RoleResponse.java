package ember.server.admin.web;

import ember.server.admin.entity.Permission;
import ember.server.admin.entity.Role;

import java.util.Set;
import java.util.stream.Collectors;

public record RoleResponse(
        Long id,
        String code,
        String name,
        String description,
        String status,
        Set<PermissionItem> permissions
) {
    public static RoleResponse from(Role role) {
        return new RoleResponse(
                role.getId(),
                role.getCode(),
                role.getName(),
                role.getDescription(),
                role.getStatus(),
                role.getPermissions().stream().map(PermissionItem::from).collect(Collectors.toSet())
        );
    }

    public record PermissionItem(Long id, String code, String name, String module, String type,
                                 String description, int sortOrder, String status) {
        public static PermissionItem from(Permission permission) {
            return new PermissionItem(permission.getId(), permission.getCode(),
                    permission.getName(), permission.getModule(), permission.getType(),
                    permission.getDescription(), permission.getSortOrder(), permission.getStatus());
        }
    }
}
