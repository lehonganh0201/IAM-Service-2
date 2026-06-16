package com.example.iam.config;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public class AppProperties {
    private IdentityProvider identityProvider = new IdentityProvider();
    private Jwt jwt = new Jwt();
    private Keycloak keycloak = new Keycloak();
    private Cors cors = new Cors();
    private Seed seed = new Seed();

    public IdentityProvider getIdentityProvider() { return identityProvider; }
    public void setIdentityProvider(IdentityProvider identityProvider) { this.identityProvider = identityProvider; }
    public Jwt getJwt() { return jwt; }
    public void setJwt(Jwt jwt) { this.jwt = jwt; }
    public Keycloak getKeycloak() { return keycloak; }
    public void setKeycloak(Keycloak keycloak) { this.keycloak = keycloak; }
    public Cors getCors() { return cors; }
    public void setCors(Cors cors) { this.cors = cors; }
    public Seed getSeed() { return seed; }
    public void setSeed(Seed seed) { this.seed = seed; }

    public static class IdentityProvider {
        private IdentityProviderType type = IdentityProviderType.SELF;
        public IdentityProviderType getType() { return type; }
        public void setType(IdentityProviderType type) { this.type = type; }
    }

    public static class Jwt {
        private String issuer = "iam-service-2";
        private String secret;
        private Duration accessTokenTtl = Duration.ofMinutes(15);
        private Duration refreshTokenTtl = Duration.ofDays(7);
        public String getIssuer() { return issuer; }
        public void setIssuer(String issuer) { this.issuer = issuer; }
        public String getSecret() { return secret; }
        public void setSecret(String secret) { this.secret = secret; }
        public Duration getAccessTokenTtl() { return accessTokenTtl; }
        public void setAccessTokenTtl(Duration accessTokenTtl) { this.accessTokenTtl = accessTokenTtl; }
        public Duration getRefreshTokenTtl() { return refreshTokenTtl; }
        public void setRefreshTokenTtl(Duration refreshTokenTtl) { this.refreshTokenTtl = refreshTokenTtl; }
    }

    public static class Keycloak {
        private String authServerUrl = "http://localhost:8081";
        private String realm = "iam-realm";
        private String userClientId = "iam-user-client";
        private String userClientSecret = "";
        private String adminClientId = "iam-admin-client";
        private String adminClientSecret = "change-me";
        private String redirectUri = "http://localhost:3000/callback";

        public String getIssuerUri() { return authServerUrl + "/realms/" + realm; }
        public String getTokenEndpoint() { return getIssuerUri() + "/protocol/openid-connect/token"; }
        public String getLogoutEndpoint() { return getIssuerUri() + "/protocol/openid-connect/logout"; }
        public String getAuthorizationEndpoint() { return getIssuerUri() + "/protocol/openid-connect/auth"; }
        public String getAuthServerUrl() { return authServerUrl; }
        public void setAuthServerUrl(String authServerUrl) { this.authServerUrl = trimTrailingSlash(authServerUrl); }
        public String getRealm() { return realm; }
        public void setRealm(String realm) { this.realm = realm; }
        public String getUserClientId() { return userClientId; }
        public void setUserClientId(String userClientId) { this.userClientId = userClientId; }
        public String getUserClientSecret() { return userClientSecret; }
        public void setUserClientSecret(String userClientSecret) { this.userClientSecret = userClientSecret; }
        public String getAdminClientId() { return adminClientId; }
        public void setAdminClientId(String adminClientId) { this.adminClientId = adminClientId; }
        public String getAdminClientSecret() { return adminClientSecret; }
        public void setAdminClientSecret(String adminClientSecret) { this.adminClientSecret = adminClientSecret; }
        public String getRedirectUri() { return redirectUri; }
        public void setRedirectUri(String redirectUri) { this.redirectUri = redirectUri; }
        private static String trimTrailingSlash(String value) {
            if (value == null) return null;
            return value.endsWith("/") ? value.substring(0, value.length() - 1) : value;
        }
    }

    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:3000", "http://localhost:8080"));
        public List<String> getAllowedOrigins() { return allowedOrigins; }
        public void setAllowedOrigins(List<String> allowedOrigins) { this.allowedOrigins = allowedOrigins; }
    }

    public static class Seed {
        private boolean enabled = true;
        private Admin admin = new Admin();
        public boolean isEnabled() { return enabled; }
        public void setEnabled(boolean enabled) { this.enabled = enabled; }
        public Admin getAdmin() { return admin; }
        public void setAdmin(Admin admin) { this.admin = admin; }
    }

    public static class Admin {
        private String username = "admin";
        private String email = "admin@example.com";
        private String fullName = "Local Admin";
        private String password;
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        public String getEmail() { return email; }
        public void setEmail(String email) { this.email = email; }
        public String getFullName() { return fullName; }
        public void setFullName(String fullName) { this.fullName = fullName; }
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
    }
}
