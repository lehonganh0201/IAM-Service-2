package com.example.iam.security;

import com.example.iam.config.AppProperties;
import com.example.iam.exception.BadRequestException;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
public class JwtKeyFactory {
    private final AppProperties properties;

    public JwtKeyFactory(AppProperties properties) {
        this.properties = properties;
    }

    public SecretKey hmacKey() {
        String secret = properties.getJwt().getSecret();
        if (!StringUtils.hasText(secret)) {
            throw new BadRequestException("APP_JWT_SECRET is required for Self-IDP mode");
        }
        byte[] keyBytes;
        try {
            keyBytes = Base64.getDecoder().decode(secret);
        } catch (IllegalArgumentException ex) {
            keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        }
        if (keyBytes.length < 32) {
            throw new BadRequestException("APP_JWT_SECRET must be at least 256 bits for HS256");
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }
}
