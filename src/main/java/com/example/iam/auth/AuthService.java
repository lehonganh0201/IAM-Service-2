package com.example.iam.auth;

import com.example.iam.auth.dto.KeycloakLoginResponse;
import com.example.iam.auth.dto.LoginRequest;
import com.example.iam.auth.dto.LogoutRequest;
import com.example.iam.auth.dto.RefreshRequest;
import com.example.iam.auth.dto.RegisterRequest;
import com.example.iam.auth.dto.TokenResponse;
import com.example.iam.config.AppProperties;
import com.example.iam.config.IdentityProviderType;
import com.example.iam.exception.BadRequestException;
import com.example.iam.keycloak.KeycloakAdminService;
import com.example.iam.user.User;
import com.example.iam.user.UserService;
import com.example.iam.user.dto.UserResponse;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final AppProperties properties;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final KeycloakAdminService keycloakAdminService;

    public AuthService(AppProperties properties, UserService userService, PasswordEncoder passwordEncoder,
                       JwtService jwtService, RefreshTokenRepository refreshTokenRepository,
                       KeycloakAdminService keycloakAdminService) {
        this.properties = properties;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.keycloakAdminService = keycloakAdminService;
    }

    public KeycloakLoginResponse keycloakLoginInfo() {
        if (properties.getIdentityProvider().getType() != IdentityProviderType.KEYCLOAK) {
            return new KeycloakLoginResponse("Self-IDP mode is enabled. Use POST /api/auth/login with username and password.", null);
        }
        AppProperties.Keycloak kc = properties.getKeycloak();
        String loginUrl = kc.getAuthorizationEndpoint()
                + "?client_id=" + encode(kc.getUserClientId())
                + "&response_type=code"
                + "&scope=" + encode("openid profile email")
                + "&redirect_uri=" + encode(kc.getRedirectUri());
        return new KeycloakLoginResponse("Please login via Keycloak", loginUrl);
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        return userService.publicRegister(request);
    }

    @Transactional
    public TokenResponse login(LoginRequest request) {
        if (properties.getIdentityProvider().getType() == IdentityProviderType.KEYCLOAK) {
            throw new BadRequestException("Keycloak mode does not accept password login in IAM backend. Use GET /api/auth/login.");
        }
        User user = userService.findActiveUserByUsername(request.username())
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!user.canAuthenticate()) throw new BadCredentialsException("Invalid credentials");
        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        TokenResponse tokenResponse = jwtService.issueSelfTokens(user);
        saveRefreshToken(user, tokenResponse.refreshToken());
        return tokenResponse;
    }

    @Transactional
    public TokenResponse refresh(RefreshRequest request) {
        if (properties.getIdentityProvider().getType() == IdentityProviderType.KEYCLOAK) {
            return keycloakAdminService.refresh(request.refreshToken());
        }
        String hash = jwtService.sha256(request.refreshToken());
        RefreshToken token = refreshTokenRepository.findByTokenHashAndRevokedFalse(hash)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (token.getExpiresAt().isBefore(Instant.now()) || !token.getUser().canAuthenticate()) {
            throw new BadCredentialsException("Invalid refresh token");
        }
        token.setRevoked(true);
        token.setRevokedAt(Instant.now());
        TokenResponse newTokens = jwtService.issueSelfTokens(token.getUser());
        saveRefreshToken(token.getUser(), newTokens.refreshToken());
        return newTokens;
    }

    @Transactional
    public void logout(LogoutRequest request) {
        if (properties.getIdentityProvider().getType() == IdentityProviderType.KEYCLOAK) {
            keycloakAdminService.logout(request.refreshToken());
            return;
        }
        String hash = jwtService.sha256(request.refreshToken());
        refreshTokenRepository.findByTokenHashAndRevokedFalse(hash).ifPresent(token -> {
            token.setRevoked(true);
            token.setRevokedAt(Instant.now());
        });
    }

    private void saveRefreshToken(User user, String rawRefreshToken) {
        RefreshToken refreshToken = new RefreshToken();
        refreshToken.setUser(user);
        refreshToken.setTokenHash(jwtService.sha256(rawRefreshToken));
        refreshToken.setExpiresAt(Instant.now().plus(properties.getJwt().getRefreshTokenTtl()));
        refreshTokenRepository.save(refreshToken);
    }

    private String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
