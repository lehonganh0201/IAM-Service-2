package com.example.iam.security;

import java.io.Serializable;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.security.access.PermissionEvaluator;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

@Component
public class DatabasePermissionEvaluator implements PermissionEvaluator {
    private final PermissionLookupService permissionLookupService;

    public DatabasePermissionEvaluator(PermissionLookupService permissionLookupService) {
        this.permissionLookupService = permissionLookupService;
    }

    @Override
    public boolean hasPermission(Authentication authentication, Object targetDomainObject, Object permission) {
        return hasRequiredPermission(authentication, permission);
    }

    @Override
    public boolean hasPermission(Authentication authentication, Serializable targetId, String targetType, Object permission) {
        return hasRequiredPermission(authentication, permission);
    }

    private boolean hasRequiredPermission(Authentication authentication, Object permission) {
        if (authentication == null || !authentication.isAuthenticated() || permission == null) {
            return false;
        }
        UUID userId = extractUserId(authentication);
        if (userId == null) {
            return false;
        }
        String required = permission.toString().trim().toUpperCase(Locale.ROOT);
        Set<String> codes = permissionLookupService.getPermissionCodes(userId);
        return codes.contains(required);
    }

    private UUID extractUserId(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        if (principal instanceof IamPrincipal iamPrincipal) {
            return iamPrincipal.userId();
        }
        return null;
    }
}
