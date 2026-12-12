package com.rajesh.emailsystem.controller;

import com.rajesh.emailsystem.dto.PreviewRequest;
import com.rajesh.emailsystem.dto.PreviewResponse;
import com.rajesh.emailsystem.model.AppUser;
import com.rajesh.emailsystem.model.EmailTemplateConfig;
import com.rajesh.emailsystem.model.RecruiterContact;
import com.rajesh.emailsystem.repository.RecruiterContactRepository;
import com.rajesh.emailsystem.security.CurrentUserService;
import com.rajesh.emailsystem.service.TemplateService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/template")
public class TemplateController {

    private final TemplateService templateService;
    private final RecruiterContactRepository contactRepo;
    private final CurrentUserService currentUserService;

    public TemplateController(
            TemplateService templateService,
            RecruiterContactRepository contactRepo,
            CurrentUserService currentUserService) {
        this.templateService = templateService;
        this.contactRepo = contactRepo;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public EmailTemplateConfig getTemplate() {
        AppUser user = currentUserService.requireCurrentUser();
        return templateService.getOrCreateTemplate(user);
    }

    @PutMapping
    public EmailTemplateConfig updateTemplate(@Valid @RequestBody EmailTemplateConfig config) {
        AppUser user = currentUserService.requireCurrentUser();
        return templateService.saveTemplate(user, config);
    }

    @PostMapping("/reset")
    public EmailTemplateConfig resetTemplate() {
        AppUser user = currentUserService.requireCurrentUser();
        return templateService.resetToDefault(user);
    }

    @PostMapping("/preview")
    public PreviewResponse previewTemplate(@RequestBody PreviewRequest request) {
        AppUser user = currentUserService.requireCurrentUser();
        RecruiterContact contact = null;
        if (request.recruiterId() != null) {
            contact = contactRepo.findByIdAndUserId(request.recruiterId(), user.getId()).orElse(null);
        }
        return templateService.renderPreview(user, request, contact);
    }
}
