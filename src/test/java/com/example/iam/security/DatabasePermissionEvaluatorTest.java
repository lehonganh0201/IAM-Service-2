package com.example.iam.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

class DatabasePermissionEvaluatorTest {
    @Test
    void hasPermissionReturnsTrueWhenPermissionExists() {
        UUID userId = UUID.randomUUID();
        PermissionLookupService lookupService = org.mockito.Mockito.mock(PermissionLookupService.class);
        when(lookupService.getPermissionCodes(userId)).thenReturn(Set.of("USER_CREATE"));
        DatabasePermissionEvaluator evaluator = new DatabasePermissionEvaluator(lookupService);
        IamPrincipal principal = new IamPrincipal(userId, null, "admin", "admin@example.com");
        var auth = new UsernamePasswordAuthenticationToken(principal, "N/A", java.util.List.of());

        assertThat(evaluator.hasPermission(auth, null, "USER_CREATE")).isTrue();
        assertThat(evaluator.hasPermission(auth, null, "ROLE_CREATE")).isFalse();
    }
}
