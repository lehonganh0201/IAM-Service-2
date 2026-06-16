package com.example.iam.user;

import com.example.iam.common.PageResponse;
import com.example.iam.user.dto.AssignRoleRequest;
import com.example.iam.user.dto.CreateUserRequest;
import com.example.iam.user.dto.ResetPasswordRequest;
import com.example.iam.user.dto.UserResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.UUID;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
@Tag(name = "Users")
public class UserController {
    private final UserService userService;
    public UserController(UserService userService) { this.userService = userService; }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasPermission(null, 'USER_CREATE')")
    public UserResponse create(@Valid @RequestBody CreateUserRequest request) {
        return userService.createUser(request);
    }

    @GetMapping
    @PreAuthorize("hasPermission(null, 'USER_READ')")
    public PageResponse<UserResponse> list(@RequestParam(required = false) String keyword,
                                           @RequestParam(defaultValue = "false") boolean includeDeleted,
                                           @PageableDefault(size = 10) Pageable pageable) {
        return userService.list(keyword, includeDeleted, pageable);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasPermission(null, 'USER_READ')")
    public UserResponse get(@PathVariable UUID id) { return userService.get(id); }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasPermission(null, 'USER_DELETE')")
    public void delete(@PathVariable UUID id) { userService.softDelete(id); }

    @PatchMapping("/{id}/lock")
    @PreAuthorize("hasPermission(null, 'USER_LOCK')")
    public UserResponse lock(@PathVariable UUID id) { return userService.lock(id); }

    @PatchMapping("/{id}/unlock")
    @PreAuthorize("hasPermission(null, 'USER_UNLOCK')")
    public UserResponse unlock(@PathVariable UUID id) { return userService.unlock(id); }

    @PatchMapping("/{id}/reset-password")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasPermission(null, 'USER_RESET_PASSWORD')")
    public void resetPassword(@PathVariable UUID id, @Valid @RequestBody ResetPasswordRequest request) {
        userService.resetPassword(id, request);
    }

    @PostMapping("/{id}/roles")
    @PreAuthorize("hasPermission(null, 'USER_ASSIGN_ROLE')")
    public UserResponse assignRole(@PathVariable UUID id, @Valid @RequestBody AssignRoleRequest request) {
        return userService.assignRole(id, request);
    }

    @DeleteMapping("/{id}/roles/{roleId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasPermission(null, 'USER_ASSIGN_ROLE')")
    public void removeRole(@PathVariable UUID id, @PathVariable UUID roleId) {
        userService.removeRole(id, roleId);
    }
}
