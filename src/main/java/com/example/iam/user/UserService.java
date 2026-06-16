package com.example.iam.user;

import com.example.iam.auth.RefreshTokenRepository;
import com.example.iam.auth.dto.RegisterRequest;
import com.example.iam.common.PageResponse;
import com.example.iam.config.AppProperties;
import com.example.iam.config.IdentityProviderType;
import com.example.iam.exception.ConflictException;
import com.example.iam.exception.NotFoundException;
import com.example.iam.keycloak.KeycloakAdminService;
import com.example.iam.role.Role;
import com.example.iam.role.RoleService;
import com.example.iam.security.PermissionLookupService;
import com.example.iam.user.dto.AssignRoleRequest;
import com.example.iam.user.dto.CreateUserRequest;
import com.example.iam.user.dto.ResetPasswordRequest;
import com.example.iam.user.dto.UserResponse;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class UserService {
    private final AppProperties properties;
    private final UserRepository userRepository;
    private final RoleService roleService;
    private final PasswordEncoder passwordEncoder;
    private final KeycloakAdminService keycloakAdminService;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PermissionLookupService permissionLookupService;

    public UserService(AppProperties properties, UserRepository userRepository, RoleService roleService,
                       PasswordEncoder passwordEncoder, KeycloakAdminService keycloakAdminService,
                       RefreshTokenRepository refreshTokenRepository, PermissionLookupService permissionLookupService) {
        this.properties = properties;
        this.userRepository = userRepository;
        this.roleService = roleService;
        this.passwordEncoder = passwordEncoder;
        this.keycloakAdminService = keycloakAdminService;
        this.refreshTokenRepository = refreshTokenRepository;
        this.permissionLookupService = permissionLookupService;
    }

    @Transactional
    public UserResponse publicRegister(RegisterRequest request) {
        CreateUserRequest create = new CreateUserRequest(request.username(), request.email(), request.fullName(), request.password(), Set.of());
        return createUser(create);
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        validateUnique(request.username(), request.email());
        String keycloakId = null;
        try {
            if (isKeycloakMode()) {
                keycloakId = keycloakAdminService.createUser(request.username(), request.email(), request.fullName(), request.password(), true);
            }
            User user = new User();
            user.setUsername(request.username().trim());
            user.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
            user.setFullName(request.fullName().trim());
            user.setEnabled(true);
            user.setLocked(false);
            user.setDeleted(false);
            user.setKeycloakUserId(keycloakId);
            if (!isKeycloakMode()) {
                user.setPasswordHash(passwordEncoder.encode(request.password()));
            }
            if (request.roleIds() != null) {
                for (UUID roleId : request.roleIds()) {
                    Role role = roleService.getActiveEntity(roleId);
                    user.getRoles().add(role);
                }
            }
            User saved = userRepository.save(user);
            permissionLookupService.evictAll();
            return UserMapper.toResponse(saved);
        } catch (RuntimeException ex) {
            if (keycloakId != null) {
                keycloakAdminService.deleteUser(keycloakId);
            }
            throw ex;
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> list(String keyword, boolean includeDeleted, Pageable pageable) {
        Page<UserResponse> page = userRepository.findAll(spec(keyword, includeDeleted), pageable).map(UserMapper::toResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public UserResponse get(UUID id) {
        return UserMapper.toResponse(getActiveWithRoles(id));
    }

    @Transactional
    public void softDelete(UUID id) {
        User user = getActiveEntity(id);
        user.setDeleted(true);
        user.setEnabled(false);
        refreshTokenRepository.revokeAllByUser(user);
        if (isKeycloakMode()) keycloakAdminService.setEnabled(user.getKeycloakUserId(), false);
        permissionLookupService.evictAll();
    }

    @Transactional
    public UserResponse lock(UUID id) {
        User user = getActiveEntity(id);
        user.setLocked(true);
        user.setEnabled(false);
        refreshTokenRepository.revokeAllByUser(user);
        if (isKeycloakMode()) keycloakAdminService.setEnabled(user.getKeycloakUserId(), false);
        permissionLookupService.evictAll();
        return UserMapper.toResponse(user);
    }

    @Transactional
    public UserResponse unlock(UUID id) {
        User user = getActiveEntity(id);
        user.setLocked(false);
        user.setEnabled(true);
        if (isKeycloakMode()) keycloakAdminService.setEnabled(user.getKeycloakUserId(), true);
        permissionLookupService.evictAll();
        return UserMapper.toResponse(user);
    }

    @Transactional
    public void resetPassword(UUID id, ResetPasswordRequest request) {
        User user = getActiveEntity(id);
        if (isKeycloakMode()) {
            keycloakAdminService.resetPassword(user.getKeycloakUserId(), request.newPassword(), Boolean.TRUE.equals(request.temporary()));
        } else {
            user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
            refreshTokenRepository.revokeAllByUser(user);
        }
    }

    @Transactional
    public UserResponse assignRole(UUID userId, AssignRoleRequest request) {
        User user = getActiveEntity(userId);
        Role role = roleService.getActiveEntity(request.roleId());
        boolean exists = user.getRoles().stream().anyMatch(r -> r.getId().equals(role.getId()));
        if (exists) throw new ConflictException("Role already assigned to user");
        user.getRoles().add(role);
        permissionLookupService.evictAll();
        return UserMapper.toResponse(user);
    }

    @Transactional
    public void removeRole(UUID userId, UUID roleId) {
        User user = getActiveEntity(userId);
        user.getRoles().removeIf(role -> role.getId().equals(roleId));
        permissionLookupService.evictAll();
    }

    public Optional<User> findActiveUserByUsername(String username) {
        return userRepository.findByUsernameIgnoreCaseAndDeletedFalse(username);
    }

    public User getActiveEntity(UUID id) {
        return userRepository.findById(id)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    private User getActiveWithRoles(UUID id) {
        return userRepository.findWithRolesByIdAndDeletedFalse(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    private void validateUnique(String username, String email) {
        if (userRepository.existsByUsernameIgnoreCaseAndDeletedFalse(username)) {
            throw new ConflictException("Username already exists");
        }
        if (userRepository.existsByEmailIgnoreCaseAndDeletedFalse(email)) {
            throw new ConflictException("Email already exists");
        }
    }

    private boolean isKeycloakMode() {
        return properties.getIdentityProvider().getType() == IdentityProviderType.KEYCLOAK;
    }

    private Specification<User> spec(String keyword, boolean includeDeleted) {
        return (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();
            if (!includeDeleted) predicates.add(cb.isFalse(root.get("deleted")));
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("username")), like),
                        cb.like(cb.lower(root.get("email")), like),
                        cb.like(cb.lower(root.get("fullName")), like)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }
}
