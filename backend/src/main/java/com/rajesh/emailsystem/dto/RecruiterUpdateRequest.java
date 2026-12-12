package com.rajesh.emailsystem.dto;

import com.rajesh.emailsystem.model.ContactStatus;
import jakarta.validation.constraints.Email;

import java.time.LocalDate;

public record RecruiterUpdateRequest(
        @Email String email,
        String firstName,
        String companyName,
        String location,
        String jobCategory,
        LocalDate datewiseimport,
        ContactStatus status
) {
}
