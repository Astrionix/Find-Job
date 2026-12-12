package com.rajesh.emailsystem.controller;

import com.rajesh.emailsystem.dto.ActionStatusResponse;
import com.rajesh.emailsystem.dto.AdminUserCreateRequest;
import com.rajesh.emailsystem.dto.AdminUserUpdateRequest;
import com.rajesh.emailsystem.dto.UserProfileDto;
import com.rajesh.emailsystem.model.AccountStatus;
import com.rajesh.emailsystem.model.AppUser;
import com.rajesh.emailsystem.security.CurrentUserService;
import com.rajesh.emailsystem.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminUserController {

    private final AuthService authService;
    private final CurrentUserService currentUserService;

    public AdminUserController(AuthService authService, CurrentUserService currentUserService) {
        this.authService = authService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public List<UserProfileDto> listUsers() {
        return authService.listAllUsers();
    }

    @PostMapping
    public UserProfileDto createUser(@Valid @RequestBody AdminUserCreateRequest request) {
        return authService.createUser(request);
    }

    @PutMapping("/{id}")
    public UserProfileDto updateUser(@PathVariable Long id, @RequestBody AdminUserUpdateRequest request) {
        AppUser actingAdmin = currentUserService.requireCurrentUser();
        return authService.updateUser(id, request, actingAdmin);
    }

    @PostMapping("/{id}/suspend")
    public UserProfileDto suspendUser(@PathVariable Long id) {
        AppUser actingAdmin = currentUserService.requireCurrentUser();
        return authService.setUserStatus(id, AccountStatus.SUSPENDED, actingAdmin);
    }

    @PostMapping("/{id}/activate")
    public UserProfileDto activateUser(@PathVariable Long id) {
        AppUser actingAdmin = currentUserService.requireCurrentUser();
        return authService.setUserStatus(id, AccountStatus.ACTIVE, actingAdmin);
    }

    @DeleteMapping("/{id}")
    public ActionStatusResponse deleteUser(@PathVariable Long id) {
        AppUser actingAdmin = currentUserService.requireCurrentUser();
        return authService.deleteUser(id, actingAdmin);
    }
}
