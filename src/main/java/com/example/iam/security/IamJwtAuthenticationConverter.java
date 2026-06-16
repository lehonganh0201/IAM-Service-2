package com.example.iam.security;

import com.example.iam.config.AppProperties;
import com.example.iam.config.IdentityProviderType;
import com.example.iam.user.User;
import com.example.iam.user.UserRepository;
import java.util.List;
import java.util.UUID;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class IamJwtAuthenticationConverter implements Converter<Jwt, UsernamePasswordAuthenticationToken> {
    private final AppProperties properties;
    private final UserRepository userRepository;

    public IamJwtAuthenticationConverter(AppProperties properties, UserRepository userRepository) {
        this.properties = properties;
        this.userRepository = userRepository;
    }

    @Override
    public UsernamePasswordAuthenticationToken convert(Jwt jwt) {
        User user = resolveUser(jwt);
        if (!user.canAuthenticate()) {
            throw invalidToken("IAM user is disabled, locked, or deleted");
        }
        IamPrincipal principal = new IamPrincipal(user.getId(), user.getKeycloakUserId(), user.getUsername(), user.getEmail());
        List<GrantedAuthority> authorities = List.of();
        UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(principal, jwt.getTokenValue(), authorities);
        authentication.setDetails(jwt);
        return authentication;
    }

    private User resolveUser(Jwt jwt) throws AuthenticationException {
        if (properties.getIdentityProvider().getType() == IdentityProviderType.KEYCLOAK) {
            return userRepository.findByKeycloakUserIdAndDeletedFalse(jwt.getSubject())
                    .orElseThrow(() -> invalidToken("Keycloak user is not synchronized in IAM database"));
        }
        String userId = jwt.getClaimAsString("user_id");
        if (userId == null || userId.isBlank()) {
            userId = jwt.getSubject();
        }
        try {
            UUID id = UUID.fromString(userId);
            return userRepository.findById(id).orElseThrow(() -> invalidToken("IAM user not found"));
        } catch (IllegalArgumentException ex) {
            return userRepository.findByUsernameIgnoreCaseAndDeletedFalse(jwt.getSubject())
                    .orElseThrow(() -> invalidToken("IAM user not found"));
        }
    }

    private OAuth2AuthenticationException invalidToken(String description) {
        return new OAuth2AuthenticationException(new OAuth2Error("invalid_token", description, null));
    }
}
