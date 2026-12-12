package com.rajesh.emailsystem.dto;

public record PreviewResponse(
        String recipientEmail,
        String resolvedName,
        String resolvedCompany,
        String subject,
        String body
) {
}
