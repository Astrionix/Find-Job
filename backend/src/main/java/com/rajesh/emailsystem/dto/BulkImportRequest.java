package com.rajesh.emailsystem.dto;

import jakarta.validation.constraints.NotBlank;

public record BulkImportRequest(
        @NotBlank(message = "Raw text containing emails must not be empty")
        String rawText
) {
}
