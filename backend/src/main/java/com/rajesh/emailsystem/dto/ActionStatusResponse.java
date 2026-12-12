package com.rajesh.emailsystem.dto;

public record ActionStatusResponse(
        boolean success,
        String message
) {
}
