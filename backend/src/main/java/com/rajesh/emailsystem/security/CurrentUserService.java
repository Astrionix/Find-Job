package com.rajesh.emailsystem.security;

import com.rajesh.emailsystem.model.AccountStatus;
import com.rajesh.emailsystem.model.AppUser;
import com.rajesh.emailsystem.repository.AppUserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Component
public class CurrentUserService {

    private final AppUserRepository userRepo;

    public CurrentUserService(AppUserRepository userRepo) {
        this.userRepo = userRepo;
    }

    public AppUser requireCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof AuthenticatedUserPrincipal principal)) {
            throw new IllegalStateException("No authenticated user in security context.");
        }
        AppUser user = userRepo.findById(principal.userId())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found."));
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            throw new IllegalStateException("Account is suspended.");
        }
        return user;
    }
}
