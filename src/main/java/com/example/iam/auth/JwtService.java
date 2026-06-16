package com.example.iam.auth;

import com.example.iam.auth.dto.TokenResponse;
import com.example.iam.config.AppProperties;
import com.example.iam.user.User;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.UUID;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
    private final ObjectProvider<JwtEncoder> jwtEncoderProvider;
    private final AppProperties properties;
    private final SecureRandom secureRandom = new SecureRandom();

    public JwtService(ObjectProvider<JwtEncoder> jwtEncoderProvider, AppProperties properties) {
        this.jwtEncoderProvider = jwtEncoderProvider;
        this.properties = properties;
    }

    public TokenResponse issueSelfTokens(User user) {
        String access = createAccessToken(user);
        String refresh = generateOpaqueToken();
        return TokenResponse.bearer(access, refresh, properties.getJwt().getAccessTokenTtl().toSeconds());
    }

    public String createAccessToken(User user) {
        JwtEncoder jwtEncoder = jwtEncoderProvider.getIfAvailable();
        if (jwtEncoder == null) {
            throw new IllegalStateException("JwtEncoder is available only in Self-IDP mode");
        }
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.getJwt().getAccessTokenTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.getJwt().getIssuer())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(user.getId().toString())
                .claim("user_id", user.getId().toString())
                .claim("username", user.getUsername())
                .claim("email", user.getEmail())
                .claim("typ", "access")
                .id(UUID.randomUUID().toString())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public String generateOpaqueToken() {
        byte[] bytes = new byte[64];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest.digest(value.getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
