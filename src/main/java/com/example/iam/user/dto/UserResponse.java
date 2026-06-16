package com.example.iam.user.dto;

import com.example.iam.role.dto.RoleSummaryResponse;
import java.time.Instant;
import java.util.Set;
import java.util.UUID;

public record UserResponse(
        UUID id,
        String keycloakUserId,
        String username,
        String email,
        String fullName,
        boolean enabled,
        boolean locked,
        boolean deleted,
        Set<RoleSummaryResponse> roles,
        Instant createdAt,
        Instant updatedAt,
        String createdBy,
        String updatedBy
) {}
