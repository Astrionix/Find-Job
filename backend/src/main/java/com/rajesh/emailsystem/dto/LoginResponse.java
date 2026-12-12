package com.rajesh.emailsystem.dto;

public record LoginResponse(
        String token,
        UserProfileDto user
) {
}
