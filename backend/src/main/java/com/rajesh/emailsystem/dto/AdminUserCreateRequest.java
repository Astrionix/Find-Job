package com.rajesh.emailsystem.dto;

import com.rajesh.emailsystem.model.AccountStatus;
import com.rajesh.emailsystem.model.UserRole;
import jakarta.validation.constraints.NotBlank;

public record AdminUserCreateRequest(
        @NotBlank String username,
        @NotBlank String password,
        String fullName,
        UserRole role,
        AccountStatus status,
        String currentCompany,
        String currentCompanyDomain
) {
}
