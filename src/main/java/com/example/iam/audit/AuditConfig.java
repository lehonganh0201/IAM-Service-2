package com.example.iam.audit;

import com.example.iam.security.IamPrincipal;
import java.util.Optional;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "auditorAware")
public class AuditConfig {
    @Bean
    public AuditorAware<String> auditorAware() {
        return () -> {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                return Optional.of("system");
            }
            Object principal = authentication.getPrincipal();
            if (principal instanceof IamPrincipal iamPrincipal) {
                return Optional.ofNullable(iamPrincipal.username()).or(() -> Optional.of("system"));
            }
            if (principal instanceof Jwt jwt) {
                String preferredUsername = jwt.getClaimAsString("preferred_username");
                return Optional.ofNullable(preferredUsername).or(() -> Optional.of(jwt.getSubject()));
            }
            return Optional.ofNullable(authentication.getName()).or(() -> Optional.of("system"));
        };
    }
}
