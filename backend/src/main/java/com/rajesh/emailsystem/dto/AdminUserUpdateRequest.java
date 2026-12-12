package com.rajesh.emailsystem.dto;

import com.rajesh.emailsystem.model.AccountStatus;
import com.rajesh.emailsystem.model.UserRole;

public record AdminUserUpdateRequest(
        String username,
        String password,
        String fullName,
        UserRole role,
        AccountStatus status,
        String currentCompany,
        String currentCompanyDomain
) {
}
