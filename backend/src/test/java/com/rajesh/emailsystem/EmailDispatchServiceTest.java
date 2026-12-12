package com.rajesh.emailsystem;

import com.rajesh.emailsystem.dto.ActionStatusResponse;
import com.rajesh.emailsystem.dto.PreviewResponse;
import com.rajesh.emailsystem.dto.SendTestEmailRequest;
import com.rajesh.emailsystem.model.*;
import com.rajesh.emailsystem.repository.AppUserRepository;
import com.rajesh.emailsystem.repository.EmailSendLogRepository;
import com.rajesh.emailsystem.repository.RecruiterContactRepository;
import com.rajesh.emailsystem.service.*;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.mail.javamail.JavaMailSenderImpl;

import java.util.List;
import java.util.Optional;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class EmailDispatchServiceTest {

    @Test
    void skipsNovelPatternsAndUsersCurrentCompanyInBothBatchAndTestMail() {
        RecruiterContactRepository contactRepo = Mockito.mock(RecruiterContactRepository.class);
        EmailSendLogRepository logRepo = Mockito.mock(EmailSendLogRepository.class);
        AppUserRepository userRepo = Mockito.mock(AppUserRepository.class);
        TemplateService templateService = Mockito.mock(TemplateService.class);
        SmtpSettingsService smtpSettingsService = Mockito.mock(SmtpSettingsService.class);
        DynamicMailSenderFactory senderFactory = Mockito.mock(DynamicMailSenderFactory.class);
        ResumeStorageService resumeStorageService = Mockito.mock(ResumeStorageService.class);
        EmailParserService emailParserService = new EmailParserService();

        AppUser user = new AppUser();
        user.setId(2L);
        user.setUsername("alex@example.com");
        user.setFullName("Alex");
        user.setRole(UserRole.USER);
        user.setStatus(AccountStatus.ACTIVE);
        user.setCurrentCompany("Acme Corp");
        user.setCurrentCompanyDomain("acmecorp.com");
        when(userRepo.findById(2L)).thenReturn(Optional.of(user));

        SmtpSettings settings = new SmtpSettings();
        settings.setId(2L);
        settings.setUser(user);
        settings.setHost("smtp.example.com");
        settings.setPort(587);
        settings.setUsername("alex@example.com");
        settings.setPassword("secret");
        settings.setDryRunMode(false);
        settings.setBlockedDomains("novelpatterns.com");
        when(smtpSettingsService.getOrCreateEntity(user)).thenReturn(settings);

        EmailTemplateConfig template = new EmailTemplateConfig();
        template.setAttachResume(false);
        when(templateService.getOrCreateTemplate(user)).thenReturn(template);
        when(resumeStorageService.getResumeResource(2L)).thenReturn(Optional.empty());

        JavaMailSenderImpl mockSender = Mockito.mock(JavaMailSenderImpl.class);
        when(mockSender.createMimeMessage()).thenAnswer(inv -> new MimeMessage(Session.getInstance(new Properties())));
        when(senderFactory.createMailSender(settings)).thenReturn(mockSender);

        RecruiterContact blockedNovel = new RecruiterContact();
        blockedNovel.setEmail("hr@novelpatterns.com");
        blockedNovel.setStatus(ContactStatus.PENDING);

        RecruiterContact blockedCurrentCompany = new RecruiterContact();
        blockedCurrentCompany.setEmail("talent@acmecorp.com");
        blockedCurrentCompany.setStatus(ContactStatus.PENDING);

        RecruiterContact allowed = new RecruiterContact();
        allowed.setEmail("hr@othercompany.org");
        allowed.setFirstName("Priya");
        allowed.setCompanyName("Othercompany");
        allowed.setStatus(ContactStatus.PENDING);

        when(templateService.renderForContact(any(RecruiterContact.class), any(EmailTemplateConfig.class)))
                .thenAnswer(inv -> {
                    RecruiterContact c = inv.getArgument(0);
                    return new PreviewResponse(c.getEmail(), c.getFirstName(), c.getCompanyName(), "Subj", "Body");
                });

        EmailDispatchService dispatchService = new EmailDispatchService(
                contactRepo, logRepo, userRepo, templateService, smtpSettingsService,
                senderFactory, resumeStorageService, emailParserService);

        dispatchService.executeBatchSync(user, List.of(blockedNovel, blockedCurrentCompany, allowed), 0, false);

        assertEquals(ContactStatus.SKIPPED, blockedNovel.getStatus());
        assertEquals(ContactStatus.SKIPPED, blockedCurrentCompany.getStatus());
        assertEquals(ContactStatus.SENT, allowed.getStatus());
        verify(mockSender, times(1)).send(any(MimeMessage.class));
        verify(logRepo, times(1)).save(any());

        // Test emails to BOTH novelpatterns.com and user's current company must be blocked
        ActionStatusResponse testNovel = dispatchService.sendTestEmail(
                user, new SendTestEmailRequest("jobs@sub.novelpatterns.com", "HR", "Novel Patterns"));
        assertFalse(testNovel.success());
        assertTrue(testNovel.message().contains("Blocked"));

        ActionStatusResponse testOwnCompany = dispatchService.sendTestEmail(
                user, new SendTestEmailRequest("hr@acmecorp.com", "HR", "Acme Corp"));
        assertFalse(testOwnCompany.success());
        assertTrue(testOwnCompany.message().contains("Blocked"));

        verify(mockSender, times(1)).send(any(MimeMessage.class));
    }
}
