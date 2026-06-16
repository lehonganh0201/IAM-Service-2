package com.example.iam.role;

import com.example.iam.permission.PermissionMapper;
import com.example.iam.role.dto.RoleResponse;
import com.example.iam.role.dto.RoleSummaryResponse;
import java.util.Comparator;
import java.util.stream.Collectors;

public final class RoleMapper {
    private RoleMapper() {}

    public static RoleResponse toResponse(Role role) {
        return new RoleResponse(role.getId(), role.getCode(), role.getName(), role.getDescription(), role.isDeleted(),
                role.getPermissions().stream()
                        .filter(p -> !p.isDeleted())
                        .sorted(Comparator.comparing(p -> p.getCode()))
                        .map(PermissionMapper::toSummary)
                        .collect(Collectors.toCollection(java.util.LinkedHashSet::new)),
                role.getCreatedAt(), role.getUpdatedAt(), role.getCreatedBy(), role.getUpdatedBy());
    }

    public static RoleSummaryResponse toSummary(Role role) {
        return new RoleSummaryResponse(role.getId(), role.getCode(), role.getName());
    }
}
