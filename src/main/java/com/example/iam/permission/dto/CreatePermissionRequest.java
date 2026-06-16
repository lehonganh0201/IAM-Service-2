package com.example.iam.permission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreatePermissionRequest(
        @NotBlank @Pattern(regexp = "^[A-Z0-9_]{3,80}$", message = "code must be uppercase letters, digits or underscore") String code,
        @NotBlank @Size(max = 150) String name,
        @Size(max = 500) String description
) {}
