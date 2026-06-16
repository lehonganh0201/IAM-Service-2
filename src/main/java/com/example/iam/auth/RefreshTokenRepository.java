package com.example.iam.auth;

import com.example.iam.user.User;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, UUID> {
    Optional<RefreshToken> findByTokenHashAndRevokedFalse(String tokenHash);

    @Modifying
    @Query("update RefreshToken rt set rt.revoked = true, rt.revokedAt = CURRENT_TIMESTAMP where rt.user = :user and rt.revoked = false")
    int revokeAllByUser(@Param("user") User user);
}
