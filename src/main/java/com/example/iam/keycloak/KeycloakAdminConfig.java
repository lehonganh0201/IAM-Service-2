package com.example.iam.keycloak;

import com.example.iam.config.AppProperties;
import org.keycloak.OAuth2Constants;
import org.keycloak.admin.client.Keycloak;
import org.keycloak.admin.client.KeycloakBuilder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KeycloakAdminConfig {
    @Bean
    @ConditionalOnProperty(name = "app.identity-provider.type", havingValue = "keycloak")
    public Keycloak keycloakAdminClient(AppProperties properties) {
        AppProperties.Keycloak kc = properties.getKeycloak();
        return KeycloakBuilder.builder()
                .serverUrl(kc.getAuthServerUrl())
                .realm(kc.getRealm())
                .grantType(OAuth2Constants.CLIENT_CREDENTIALS)
                .clientId(kc.getAdminClientId())
                .clientSecret(kc.getAdminClientSecret())
                .build();
    }
}
