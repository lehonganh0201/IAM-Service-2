package com.example.iam.permission.dto;

import java.util.UUID;

public record PermissionSummaryResponse(UUID id, String code, String name) {}
