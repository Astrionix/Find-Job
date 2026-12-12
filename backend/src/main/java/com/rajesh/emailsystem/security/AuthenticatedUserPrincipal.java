package com.rajesh.emailsystem.security;

import com.rajesh.emailsystem.model.UserRole;

public record AuthenticatedUserPrincipal(
        Long userId,
        String username,
        UserRole role
) {
}
