package com.example.iam.user;

import com.example.iam.role.RoleMapper;
import com.example.iam.user.dto.UserResponse;
import java.util.Comparator;
import java.util.stream.Collectors;

public final class UserMapper {
    private UserMapper() {}

    public static UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(), user.getKeycloakUserId(), user.getUsername(), user.getEmail(), user.getFullName(),
                user.isEnabled(), user.isLocked(), user.isDeleted(),
                user.getRoles().stream()
                        .filter(role -> !role.isDeleted())
                        .sorted(Comparator.comparing(role -> role.getCode()))
                        .map(RoleMapper::toSummary)
                        .collect(Collectors.toCollection(java.util.LinkedHashSet::new)),
                user.getCreatedAt(), user.getUpdatedAt(), user.getCreatedBy(), user.getUpdatedBy());
    }
}
