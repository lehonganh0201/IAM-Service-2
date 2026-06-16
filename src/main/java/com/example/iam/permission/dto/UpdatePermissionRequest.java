package com.example.iam.permission.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdatePermissionRequest(@NotBlank @Size(max = 150) String name, @Size(max = 500) String description) {}
