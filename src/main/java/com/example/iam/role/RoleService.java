package com.example.iam.role;

import com.example.iam.common.PageResponse;
import com.example.iam.exception.ConflictException;
import com.example.iam.exception.NotFoundException;
import com.example.iam.permission.Permission;
import com.example.iam.permission.PermissionService;
import com.example.iam.role.dto.AssignPermissionRequest;
import com.example.iam.role.dto.CreateRoleRequest;
import com.example.iam.role.dto.RoleResponse;
import com.example.iam.role.dto.UpdateRoleRequest;
import com.example.iam.security.PermissionLookupService;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class RoleService {
    private final RoleRepository roleRepository;
    private final PermissionService permissionService;
    private final PermissionLookupService permissionLookupService;

    public RoleService(RoleRepository roleRepository, PermissionService permissionService, PermissionLookupService permissionLookupService) {
        this.roleRepository = roleRepository;
        this.permissionService = permissionService;
        this.permissionLookupService = permissionLookupService;
    }

    @Transactional
    public RoleResponse create(CreateRoleRequest request) {
        String code = normalizeCode(request.code());
        if (roleRepository.existsByCodeIgnoreCaseAndDeletedFalse(code)) {
            throw new ConflictException("Role code already exists: " + code);
        }
        Role role = new Role();
        role.setCode(code);
        role.setName(request.name().trim());
        role.setDescription(request.description());
        return RoleMapper.toResponse(roleRepository.save(role));
    }

    @Transactional(readOnly = true)
    public PageResponse<RoleResponse> list(String keyword, boolean includeDeleted, Pageable pageable) {
        Page<RoleResponse> page = roleRepository.findAll(spec(keyword, includeDeleted), pageable).map(RoleMapper::toResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public RoleResponse get(UUID id) {
        return RoleMapper.toResponse(getActiveEntity(id));
    }

    @Transactional
    public RoleResponse update(UUID id, UpdateRoleRequest request) {
        Role role = getActiveEntity(id);
        role.setName(request.name().trim());
        role.setDescription(request.description());
        permissionLookupService.evictAll();
        return RoleMapper.toResponse(role);
    }

    @Transactional
    public void softDelete(UUID id) {
        Role role = getActiveEntity(id);
        role.setDeleted(true);
        permissionLookupService.evictAll();
    }

    @Transactional
    public RoleResponse assignPermission(UUID roleId, AssignPermissionRequest request) {
        Role role = getActiveEntity(roleId);
        Permission permission = permissionService.getActiveEntity(request.permissionId());
        boolean exists = role.getPermissions().stream().anyMatch(p -> p.getId().equals(permission.getId()));
        if (exists) throw new ConflictException("Permission already assigned to role");
        role.getPermissions().add(permission);
        permissionLookupService.evictAll();
        return RoleMapper.toResponse(role);
    }

    @Transactional
    public void removePermission(UUID roleId, UUID permissionId) {
        Role role = getActiveEntity(roleId);
        role.getPermissions().removeIf(p -> p.getId().equals(permissionId));
        permissionLookupService.evictAll();
    }

    public Role getActiveEntity(UUID id) {
        return roleRepository.findById(id)
                .filter(r -> !r.isDeleted())
                .orElseThrow(() -> new NotFoundException("Role not found"));
    }

    private Specification<Role> spec(String keyword, boolean includeDeleted) {
        return (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();
            if (!includeDeleted) predicates.add(cb.isFalse(root.get("deleted")));
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(cb.like(cb.lower(root.get("code")), like), cb.like(cb.lower(root.get("name")), like)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
