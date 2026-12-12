package com.rajesh.emailsystem.service;

import com.rajesh.emailsystem.dto.PreviewRequest;
import com.rajesh.emailsystem.dto.PreviewResponse;
import com.rajesh.emailsystem.model.AppUser;
import com.rajesh.emailsystem.model.EmailTemplateConfig;
import com.rajesh.emailsystem.model.RecruiterContact;
import com.rajesh.emailsystem.repository.EmailTemplateConfigRepository;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TemplateService {

    public static final String DEFAULT_SUBJECT =
            "Application for {{role}} Position - {{senderName}} ({{experience}} Exp)";

    public static final String DEFAULT_BODY = """
            Hi {{name}},

            I hope you are doing well. I am writing to explore any suitable {{role}} opportunities {{companyPhrase}}. With {{experience}} of hands-on experience building scalable Java applications in fintech and enterprise domains, I would love to be considered for relevant openings with your team.

            My core competencies include:

              - Backend: Java, Multithreading, Spring Boot, Spring, JPA, and Hibernate
              - Architecture & Messaging: Microservices, RESTful APIs, and Apache Kafka
              - Databases: MySQL and MongoDB
              - Cloud & DevOps: AWS (EC2, S3, Lambda), Docker, and Maven
              - Frontend: Angular
              - Version Control: Git, GitHub, and SVN

            In my recent role, I designed high-performance REST APIs and MIS reporting pipelines, improving data processing speed by 30% and significantly reducing manual effort.

            I have attached my resume for your review (Current Location: Noida / Delhi NCR | Open to: Pan India & Hybrid/Remote). Please let me know if my profile aligns with any current requirements, and I would be happy to connect at your convenience.

            Thank you for your time and consideration.

            Best regards,
            {{senderName}}
            {{senderPhone}} | {{senderEmail}}
            """;

    private final EmailTemplateConfigRepository templateRepo;

    public TemplateService(EmailTemplateConfigRepository templateRepo) {
        this.templateRepo = templateRepo;
    }

    public EmailTemplateConfig getOrCreateTemplate(AppUser user) {
        if (user == null || user.getId() == null) {
            return getOrCreateTemplate();
        }
        return templateRepo.findByUserId(user.getId())
                .or(() -> user.getId() == 1L ? templateRepo.findById(1L).map(t -> {
                    t.setUser(user);
                    return templateRepo.save(t);
                }) : Optional.empty())
                .orElseGet(() -> templateRepo.save(createDefaultConfigForUser(user)));
    }

    public EmailTemplateConfig getOrCreateTemplate() {
        return templateRepo.findById(1L).orElseGet(() -> templateRepo.save(createDefaultConfig()));
    }

    public EmailTemplateConfig saveTemplate(AppUser user, EmailTemplateConfig updated) {
        EmailTemplateConfig existing = getOrCreateTemplate(user);
        existing.setSubjectTemplate(updated.getSubjectTemplate());
        existing.setBodyTemplate(updated.getBodyTemplate());
        existing.setTargetRole(updated.getTargetRole());
        existing.setYearsExperience(updated.getYearsExperience());
        existing.setSenderName(updated.getSenderName());
        existing.setSenderPhone(updated.getSenderPhone());
        existing.setSenderEmail(updated.getSenderEmail());
        existing.setAttachResume(updated.isAttachResume());
        return templateRepo.save(existing);
    }

    public EmailTemplateConfig saveTemplate(EmailTemplateConfig updated) {
        return saveTemplate(null, updated);
    }

    public EmailTemplateConfig resetToDefault(AppUser user) {
        EmailTemplateConfig defaults = user != null ? createDefaultConfigForUser(user) : createDefaultConfig();
        return templateRepo.save(defaults);
    }

    public EmailTemplateConfig resetToDefault() {
        return templateRepo.save(createDefaultConfig());
    }

    public PreviewResponse renderForContact(RecruiterContact contact, EmailTemplateConfig config) {
        String resolvedName = (contact.getFirstName() != null && !contact.getFirstName().isBlank())
                ? contact.getFirstName().trim()
                : "Hiring Team";
        String resolvedCompany = (contact.getCompanyName() != null && !contact.getCompanyName().isBlank())
                ? contact.getCompanyName().trim()
                : "";

        String subject = applyPlaceholders(config.getSubjectTemplate(), resolvedName, resolvedCompany, config);
        String body = applyPlaceholders(config.getBodyTemplate(), resolvedName, resolvedCompany, config);

        return new PreviewResponse(
                contact.getEmail(),
                resolvedName,
                resolvedCompany.isEmpty() ? "your organization" : resolvedCompany,
                subject,
                body
        );
    }

    public PreviewResponse renderPreview(AppUser user, PreviewRequest request, RecruiterContact contactOpt) {
        EmailTemplateConfig saved = getOrCreateTemplate(user);

        EmailTemplateConfig effective = new EmailTemplateConfig();
        effective.setSubjectTemplate(nonBlankOr(request.subjectTemplate(), saved.getSubjectTemplate()));
        effective.setBodyTemplate(nonBlankOr(request.bodyTemplate(), saved.getBodyTemplate()));
        effective.setTargetRole(nonBlankOr(request.targetRole(), saved.getTargetRole()));
        effective.setYearsExperience(nonBlankOr(request.yearsExperience(), saved.getYearsExperience()));
        effective.setSenderName(nonBlankOr(request.senderName(), saved.getSenderName()));
        effective.setSenderPhone(nonBlankOr(request.senderPhone(), saved.getSenderPhone()));
        effective.setSenderEmail(nonBlankOr(request.senderEmail(), saved.getSenderEmail()));

        String name = nonBlankOr(request.firstName(),
                contactOpt != null ? contactOpt.getFirstName() : "Shubham");
        String company = request.companyName() != null
                ? request.companyName().trim()
                : (contactOpt != null && contactOpt.getCompanyName() != null ? contactOpt.getCompanyName() : "I-qode.com");
        String email = nonBlankOr(request.email(),
                contactOpt != null ? contactOpt.getEmail() : "shubham@i-qode.com");

        String subject = applyPlaceholders(effective.getSubjectTemplate(), name, company, effective);
        String body = applyPlaceholders(effective.getBodyTemplate(), name, company, effective);

        return new PreviewResponse(
                email,
                name,
                company.isEmpty() ? "your organization" : company,
                subject,
                body
        );
    }

    public PreviewResponse renderPreview(PreviewRequest request, RecruiterContact contactOpt) {
        return renderPreview(null, request, contactOpt);
    }

    private String applyPlaceholders(String template, String name, String company, EmailTemplateConfig config) {
        String companyDisplay = (company == null || company.isBlank()) ? "your organization" : company.trim();
        String companyPhrase = (company == null || company.isBlank())
                ? "with your organization"
                : "at " + company.trim();

        return template
                .replace("{{name}}", name)
                .replace("{{company}}", companyDisplay)
                .replace("{{companyPhrase}}", companyPhrase)
                .replace("{{role}}", safe(config.getTargetRole()))
                .replace("{{experience}}", safe(config.getYearsExperience()))
                .replace("{{senderName}}", safe(config.getSenderName()))
                .replace("{{senderPhone}}", safe(config.getSenderPhone()))
                .replace("{{senderEmail}}", safe(config.getSenderEmail()));
    }

    private EmailTemplateConfig createDefaultConfigForUser(AppUser user) {
        EmailTemplateConfig config = createDefaultConfig();
        config.setId(user.getId());
        config.setUser(user);
        if (user.getId() != 1L) {
            config.setSenderName(user.getFullName() != null && !user.getFullName().isBlank()
                    ? user.getFullName().trim()
                    : user.getUsername());
            config.setSenderEmail(user.getUsername() != null && user.getUsername().contains("@")
                    ? user.getUsername().trim()
                    : "");
            config.setSenderPhone("");
        }
        return config;
    }

    private EmailTemplateConfig createDefaultConfig() {
        EmailTemplateConfig config = new EmailTemplateConfig();
        config.setId(1L);
        config.setSubjectTemplate(DEFAULT_SUBJECT);
        config.setBodyTemplate(DEFAULT_BODY);
        config.setTargetRole("Java Developer");
        config.setYearsExperience("4+ years");
        config.setSenderName("Rajesh Kumar Chaudhari");
        config.setSenderPhone("+91-8503042474");
        config.setSenderEmail("rajeshkumar76249@gmail.com");
        config.setAttachResume(true);
        return config;
    }

    private String nonBlankOr(String value, String fallback) {
        return (value != null && !value.isBlank()) ? value.trim() : fallback;
    }

    private String safe(String value) {
        return value != null ? value : "";
    }
}
