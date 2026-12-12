package com.rajesh.emailsystem.dto;

public record SmtpSettingsDto(
        String host,
        int port,
        String username,
        String password,
        boolean hasPassword,
        String senderDisplayName,
        boolean startTlsEnabled,
        boolean sslEnabled,
        boolean dryRunMode,
        int delayBetweenEmailsMs,
        String blockedDomains
) {
}
