package com.rajesh.emailsystem.dto;

import java.time.Instant;

public record BatchProgressResponse(
        boolean running,
        boolean cancelRequested,
        boolean dryRun,
        int total,
        int processed,
        int sentCount,
        int failedCount,
        String currentRecipient,
        String lastMessage,
        Instant startedAt,
        Instant finishedAt
) {
}
