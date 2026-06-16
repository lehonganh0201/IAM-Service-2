package com.example.iam.role.dto;

import com.example.iam.permission.dto.PermissionSummaryResponse;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record RoleResponse(
        UUID id,
        String code,
        String name,
        String description,
        boolean deleted,
        Set<PermissionSummaryResponse> permissions,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy
) {}
