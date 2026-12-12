package com.rajesh.emailsystem.dto;

public record ResumeInfoResponse(
        boolean available,
        String fileName,
        long sizeBytes,
        String sourceLocation
) {
}
