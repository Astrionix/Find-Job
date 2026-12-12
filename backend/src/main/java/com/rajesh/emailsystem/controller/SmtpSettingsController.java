package com.rajesh.emailsystem.controller;

import com.rajesh.emailsystem.dto.ActionStatusResponse;
import com.rajesh.emailsystem.dto.SmtpSettingsDto;
import com.rajesh.emailsystem.model.AppUser;
import com.rajesh.emailsystem.security.CurrentUserService;
import com.rajesh.emailsystem.service.SmtpSettingsService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/smtp")
public class SmtpSettingsController {

    private final SmtpSettingsService smtpSettingsService;
    private final CurrentUserService currentUserService;

    public SmtpSettingsController(SmtpSettingsService smtpSettingsService, CurrentUserService currentUserService) {
        this.smtpSettingsService = smtpSettingsService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public SmtpSettingsDto getSettings() {
        AppUser user = currentUserService.requireCurrentUser();
        return smtpSettingsService.getSettingsDto(user);
    }

    @PutMapping
    public SmtpSettingsDto updateSettings(@RequestBody SmtpSettingsDto dto) {
        AppUser user = currentUserService.requireCurrentUser();
        return smtpSettingsService.saveSettings(user, dto);
    }

    @PostMapping("/test-connection")
    public ActionStatusResponse testConnection() {
        AppUser user = currentUserService.requireCurrentUser();
        return smtpSettingsService.testConnection(user);
    }
}
