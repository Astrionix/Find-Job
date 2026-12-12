package com.rajesh.emailsystem.dto;

import com.rajesh.emailsystem.model.RecruiterContact;

import java.util.List;

public record BulkImportResponse(
        int totalDetected,
        int newlyAdded,
        int duplicatesSkipped,
        int blockedSkipped,
        List<RecruiterContact> addedContacts
) {
}
