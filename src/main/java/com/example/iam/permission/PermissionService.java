package com.example.iam.permission;

import com.example.iam.common.PageResponse;
import com.example.iam.exception.ConflictException;
import com.example.iam.exception.NotFoundException;
import com.example.iam.permission.dto.CreatePermissionRequest;
import com.example.iam.permission.dto.PermissionResponse;
import com.example.iam.permission.dto.UpdatePermissionRequest;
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
public class PermissionService {
    private final PermissionRepository permissionRepository;
    private final PermissionLookupService permissionLookupService;

    public PermissionService(PermissionRepository permissionRepository, PermissionLookupService permissionLookupService) {
        this.permissionRepository = permissionRepository;
        this.permissionLookupService = permissionLookupService;
    }

    @Transactional
    public PermissionResponse create(CreatePermissionRequest request) {
        String code = normalizeCode(request.code());
        if (permissionRepository.existsByCodeIgnoreCaseAndDeletedFalse(code)) {
            throw new ConflictException("Permission code already exists: " + code);
        }
        Permission permission = new Permission();
        permission.setCode(code);
        permission.setName(request.name().trim());
        permission.setDescription(request.description());
        return PermissionMapper.toResponse(permissionRepository.save(permission));
    }

    @Transactional(readOnly = true)
    public PageResponse<PermissionResponse> list(String keyword, boolean includeDeleted, Pageable pageable) {
        Page<PermissionResponse> page = permissionRepository.findAll(spec(keyword, includeDeleted), pageable)
                .map(PermissionMapper::toResponse);
        return PageResponse.from(page);
    }

    @Transactional(readOnly = true)
    public PermissionResponse get(UUID id) {
        return PermissionMapper.toResponse(getActiveEntity(id));
    }

    @Transactional
    public PermissionResponse update(UUID id, UpdatePermissionRequest request) {
        Permission permission = getActiveEntity(id);
        permission.setName(request.name().trim());
        permission.setDescription(request.description());
        permissionLookupService.evictAll();
        return PermissionMapper.toResponse(permission);
    }

    @Transactional
    public void softDelete(UUID id) {
        Permission permission = getActiveEntity(id);
        permission.setDeleted(true);
        permissionLookupService.evictAll();
    }

    public Permission getActiveEntity(UUID id) {
        return permissionRepository.findById(id)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new NotFoundException("Permission not found"));
    }

    private Specification<Permission> spec(String keyword, boolean includeDeleted) {
        return (root, query, cb) -> {
            var predicates = new ArrayList<Predicate>();
            if (!includeDeleted) predicates.add(cb.isFalse(root.get("deleted")));
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("code")), like),
                        cb.like(cb.lower(root.get("name")), like)));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private String normalizeCode(String code) {
        return code.trim().toUpperCase(Locale.ROOT);
    }
}
