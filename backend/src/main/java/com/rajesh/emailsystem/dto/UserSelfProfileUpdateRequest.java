package com.rajesh.emailsystem.dto;

public record UserSelfProfileUpdateRequest(
        String fullName,
        String currentCompany,
        String currentCompanyDomain,
        String newPassword
) {
}
