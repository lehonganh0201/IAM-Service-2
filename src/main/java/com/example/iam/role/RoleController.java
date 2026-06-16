package com.example.iam.role;

import com.example.iam.common.PageResponse;
import com.example.iam.role.dto.AssignPermissionRequest;
import com.example.iam.role.dto.CreateRoleRequest;
import com.example.iam.role.dto.RoleResponse;
import com.example.iam.role.dto.UpdateRoleRequest;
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
@RequestMapping("/api/roles")
@Tag(name = "Roles")
public class RoleController {
    private final RoleService roleService;
    public RoleController(RoleService roleService) { this.roleService = roleService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasPermission(null, 'ROLE_CREATE')")
    public RoleResponse create(@Valid @RequestBody CreateRoleRequest request) { return roleService.create(request); }

    @GetMapping
    @PreAuthorize("hasPermission(null, 'ROLE_READ')")
    public PageResponse<RoleResponse> list(@RequestParam(required = false) String keyword,
                                           @RequestParam(defaultValue = "false") boolean includeDeleted,
                                           @PageableDefault(size = 10) Pageable pageable) {
        return roleService.list(keyword, includeDeleted, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasPermission(null, 'ROLE_READ')")
    public RoleResponse get(@PathVariable UUID id) { return roleService.get(id); }

    @PutMapping("/{id}")
    @PreAuthorize("hasPermission(null, 'ROLE_UPDATE')")
    public RoleResponse update(@PathVariable UUID id, @Valid @RequestBody UpdateRoleRequest request) { return roleService.update(id, request); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasPermission(null, 'ROLE_DELETE')")
    public void delete(@PathVariable UUID id) { roleService.softDelete(id); }

    @PostMapping("/{roleId}/permissions")
    @PreAuthorize("hasPermission(null, 'ROLE_ASSIGN_PERMISSION')")
    public RoleResponse assignPermission(@PathVariable UUID roleId, @Valid @RequestBody AssignPermissionRequest request) {
        return roleService.assignPermission(roleId, request);
    }

    @DeleteMapping("/{roleId}/permissions/{permissionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasPermission(null, 'ROLE_ASSIGN_PERMISSION')")
    public void removePermission(@PathVariable UUID roleId, @PathVariable UUID permissionId) {
        roleService.removePermission(roleId, permissionId);
    }
}
