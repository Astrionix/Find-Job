package com.rajesh.emailsystem.dto;

import com.rajesh.emailsystem.model.RecruiterContact;

import java.util.List;
import java.util.Map;

public record PdfImportResponse(
        String fileName,
        List<String> matchedSections,
        Map<String, Integer> sectionCounts,
        int totalDetected,
        int newlyAdded,
        int duplicatesSkipped,
        int blockedSkipped,
        List<RecruiterContact> addedContacts
) {
}
