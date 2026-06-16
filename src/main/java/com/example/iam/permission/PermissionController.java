package com.example.iam.permission;

import com.example.iam.common.PageResponse;
import com.example.iam.permission.dto.CreatePermissionRequest;
import com.example.iam.permission.dto.PermissionResponse;
import com.example.iam.permission.dto.UpdatePermissionRequest;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/permissions")
@Tag(name = "Permissions")
public class PermissionController {
    private final PermissionService permissionService;

    public PermissionController(PermissionService permissionService) {
        this.permissionService = permissionService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasPermission(null, 'PERMISSION_CREATE')")
    public PermissionResponse create(@Valid @RequestBody CreatePermissionRequest request) {
        return permissionService.create(request);
    }

    @GetMapping
    @PreAuthorize("hasPermission(null, 'PERMISSION_READ')")
    public PageResponse<PermissionResponse> list(@RequestParam(required = false) String keyword,
                                                 @RequestParam(defaultValue = "false") boolean includeDeleted,
                                                 @PageableDefault(size = 10) Pageable pageable) {
        return permissionService.list(keyword, includeDeleted, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasPermission(null, 'PERMISSION_READ')")
    public PermissionResponse get(@PathVariable UUID id) {
        return permissionService.get(id);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasPermission(null, 'PERMISSION_UPDATE')")
    public PermissionResponse update(@PathVariable UUID id, @Valid @RequestBody UpdatePermissionRequest request) {
        return permissionService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasPermission(null, 'PERMISSION_DELETE')")
    public void delete(@PathVariable UUID id) {
        permissionService.softDelete(id);
    }
}
