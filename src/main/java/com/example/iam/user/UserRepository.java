package com.example.iam.user;

import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, UUID>, JpaSpecificationExecutor<User> {
    Optional<User> findByUsernameIgnoreCaseAndDeletedFalse(String username);
    Optional<User> findByEmailIgnoreCaseAndDeletedFalse(String email);
    Optional<User> findByKeycloakUserIdAndDeletedFalse(String keycloakUserId);
    boolean existsByUsernameIgnoreCaseAndDeletedFalse(String username);
    boolean existsByEmailIgnoreCaseAndDeletedFalse(String email);

    @EntityGraph(attributePaths = {"roles", "roles.permissions"})
    Optional<User> findWithRolesByIdAndDeletedFalse(UUID id);

    @Query("select distinct p.code from User u join u.roles r join r.permissions p " +
            "where u.id = :userId and u.deleted = false and u.enabled = true and u.locked = false " +
            "and r.deleted = false and p.deleted = false")
    Set<String> findPermissionCodesByUserId(@Param("userId") UUID userId);
}
