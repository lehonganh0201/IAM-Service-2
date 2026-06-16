package com.example.iam.permission;

import com.example.iam.permission.dto.PermissionResponse;
import com.example.iam.permission.dto.PermissionSummaryResponse;

public final class PermissionMapper {
    private PermissionMapper() {}

    public static PermissionResponse toResponse(Permission p) {
        return new PermissionResponse(p.getId(), p.getCode(), p.getName(), p.getDescription(), p.isDeleted(),
                p.getCreatedAt(), p.getUpdatedAt(), p.getCreatedBy(), p.getUpdatedBy());
    }

    public static PermissionSummaryResponse toSummary(Permission p) {
        return new PermissionSummaryResponse(p.getId(), p.getCode(), p.getName());
    }
}
