package com.example.iam.keycloak;

import com.example.iam.auth.dto.TokenResponse;
import com.example.iam.config.AppProperties;
import com.example.iam.exception.ApiException;
import com.example.iam.exception.BadRequestException;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.util.List;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.representations.idm.CredentialRepresentation;
import org.keycloak.representations.idm.UserRepresentation;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;

@Service
public class KeycloakAdminService {
    private final AppProperties properties;
    private final ObjectProvider<Keycloak> keycloakProvider;
    private final RestClient restClient;

    public KeycloakAdminService(AppProperties properties, ObjectProvider<Keycloak> keycloakProvider, RestClient restClient) {
        this.properties = properties;
        this.keycloakProvider = keycloakProvider;
        this.restClient = restClient;
    }

    public String createUser(String username, String email, String fullName, String password, boolean enabled) {
        UserRepresentation user = new UserRepresentation();
        user.setUsername(username);
        user.setEmail(email);
        user.setFirstName(fullName);
        user.setEnabled(enabled);
        user.setEmailVerified(false);
        try (Response response = keycloak().realm(realm()).users().create(user)) {
            int status = response.getStatus();
            if (status != 201) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "KEYCLOAK_CREATE_USER_FAILED", "Keycloak create user failed with status " + status);
            }
            String id = extractCreatedId(response.getLocation());
            resetPassword(id, password, false);
            return id;
        }
    }

    public void deleteUser(String keycloakUserId) {
        if (!StringUtils.hasText(keycloakUserId)) return;
        try {
            keycloak().realm(realm()).users().get(keycloakUserId).remove();
        } catch (Exception ignored) {
            // Rollback helper: caller will return original DB error; do not log token/password.
        }
    }

    public void setEnabled(String keycloakUserId, boolean enabled) {
        if (!StringUtils.hasText(keycloakUserId)) return;
        UserRepresentation user = new UserRepresentation();
        user.setEnabled(enabled);
        keycloak().realm(realm()).users().get(keycloakUserId).update(user);
    }

    public void resetPassword(String keycloakUserId, String password, boolean temporary) {
        if (!StringUtils.hasText(keycloakUserId)) throw new BadRequestException("Missing keycloakUserId");
        CredentialRepresentation credential = new CredentialRepresentation();
        credential.setType(CredentialRepresentation.PASSWORD);
        credential.setValue(password);
        credential.setTemporary(temporary);
        keycloak().realm(realm()).users().get(keycloakUserId).resetPassword(credential);
    }

    public void logout(String refreshToken) {
        AppProperties.Keycloak kc = properties.getKeycloak();
        MultiValueMap<String, String> form = clientForm(kc.getUserClientId(), kc.getUserClientSecret());
        form.add("refresh_token", refreshToken);
        restClient.post()
                .uri(kc.getLogoutEndpoint())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .toBodilessEntity();
    }

    public TokenResponse refresh(String refreshToken) {
        AppProperties.Keycloak kc = properties.getKeycloak();
        MultiValueMap<String, String> form = clientForm(kc.getUserClientId(), kc.getUserClientSecret());
        form.add("grant_type", "refresh_token");
        form.add("refresh_token", refreshToken);
        KeycloakTokenResponse response = restClient.post()
                .uri(kc.getTokenEndpoint())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(form)
                .retrieve()
                .body(KeycloakTokenResponse.class);
        if (response == null) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "KEYCLOAK_REFRESH_FAILED", "Keycloak token endpoint returned empty response");
        }
        return TokenResponse.bearer(response.accessToken(), response.refreshToken(), response.expiresIn());
    }

    private MultiValueMap<String, String> clientForm(String clientId, String clientSecret) {
        MultiValueMap<String, String> form = new LinkedMultiValueMap<>();
        form.add("client_id", clientId);
        if (StringUtils.hasText(clientSecret)) {
            form.add("client_secret", clientSecret);
        }
        return form;
    }

    private String extractCreatedId(URI location) {
        if (location == null) throw new ApiException(HttpStatus.BAD_GATEWAY, "KEYCLOAK_LOCATION_MISSING", "Keycloak did not return user Location header");
        String path = location.getPath();
        return path.substring(path.lastIndexOf('/') + 1);
    }

    private Keycloak keycloak() {
        Keycloak keycloak = keycloakProvider.getIfAvailable();
        if (keycloak == null) throw new BadRequestException("Keycloak mode is not enabled");
        return keycloak;
    }

    private String realm() {
        return properties.getKeycloak().getRealm();
    }
}
