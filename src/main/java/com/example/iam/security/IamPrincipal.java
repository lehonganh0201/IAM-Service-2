package com.example.iam.security;

import java.util.UUID;

public record IamPrincipal(UUID userId, String keycloakUserId, String username, String email) {}
