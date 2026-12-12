package com.rajesh.emailsystem;

import com.rajesh.emailsystem.dto.*;
import com.rajesh.emailsystem.model.*;
import com.rajesh.emailsystem.repository.*;
import com.rajesh.emailsystem.security.TokenService;
import com.rajesh.emailsystem.service.*;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthAndSchedulerServiceTest {

    @Test
    void supportsAdminLoginUserManagementSuspendAndTokenValidation() {
        AppUserRepository userRepo = Mockito.mock(AppUserRepository.class);
        SmtpSettingsRepository smtpRepo = Mockito.mock(SmtpSettingsRepository.class);
        EmailTemplateConfigRepository templateRepo = Mockito.mock(EmailTemplateConfigRepository.class);
        RecruiterContactRepository contactRepo = Mockito.mock(RecruiterContactRepository.class);
        EmailSendLogRepository logRepo = Mockito.mock(EmailSendLogRepository.class);
        ScheduledCampaignRepository scheduleRepo = Mockito.mock(ScheduledCampaignRepository.class);
        SmtpSettingsService smtpService = Mockito.mock(SmtpSettingsService.class);
        TemplateService templateService = Mockito.mock(TemplateService.class);
        ResumeStorageService resumeService = Mockito.mock(ResumeStorageService.class);
        PasswordEncoder encoder = new BCryptPasswordEncoder();
        TokenService tokenService = new TokenService("test-secret-key-for-unit-tests-123456", 24);

        AppUser admin = new AppUser();
        admin.setId(1L);
        admin.setUsername("admin@demo#");
        admin.setPasswordHash(encoder.encode("admin@erikjfh45689!"));
        admin.setRole(UserRole.ADMIN);
        admin.setStatus(AccountStatus.ACTIVE);

        when(userRepo.findByUsernameIgnoreCase("admin@demo#")).thenReturn(Optional.of(admin));
        when(smtpRepo.findByUserId(1L)).thenReturn(Optional.empty());

        AuthService authService = new AuthService(
                userRepo, smtpRepo, templateRepo, contactRepo, logRepo, scheduleRepo,
                smtpService, templateService, resumeService, encoder, tokenService);

        LoginResponse login = authService.login(new LoginRequest("admin@demo#", "admin@erikjfh45689!"));
        assertNotNull(login.token());
        assertEquals(UserRole.ADMIN, login.user().role());
        assertTrue(tokenService.verifyToken(login.token()).isPresent());

        // Create user
        when(userRepo.existsByUsernameIgnoreCase("alice")).thenReturn(false);
        when(userRepo.save(any(AppUser.class))).thenAnswer(inv -> {
            AppUser u = inv.getArgument(0);
            if (u.getId() == null) u.setId(2L);
            return u;
        });

        UserProfileDto created = authService.createUser(new AdminUserCreateRequest(
                "alice", "pass1234", "Alice Dev", UserRole.USER, AccountStatus.ACTIVE,
                "Example Inc", "example.com"));
        assertEquals("alice", created.username());
        assertEquals("example.com", created.currentCompanyDomain());
        verify(smtpService, times(2)).getOrCreateEntity(any(AppUser.class));
        verify(templateService, times(2)).getOrCreateTemplate(any(AppUser.class));

        // Suspend blocks login
        AppUser alice = new AppUser();
        alice.setId(2L);
        alice.setUsername("alice");
        alice.setPasswordHash(encoder.encode("pass1234"));
        alice.setRole(UserRole.USER);
        alice.setStatus(AccountStatus.ACTIVE);
        when(userRepo.findById(2L)).thenReturn(Optional.of(alice));
        when(userRepo.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(alice));

        UserProfileDto suspended = authService.setUserStatus(2L, AccountStatus.SUSPENDED, admin);
        assertEquals(AccountStatus.SUSPENDED, suspended.status());
        assertThrows(IllegalStateException.class,
                () -> authService.login(new LoginRequest("alice", "pass1234")));

        // Delete removes owned data
        ActionStatusResponse deleted = authService.deleteUser(2L, admin);
        assertTrue(deleted.success());
        verify(scheduleRepo).deleteByUserId(2L);
        verify(logRepo).deleteByUserId(2L);
        verify(contactRepo).deleteByUserId(2L);
        verify(userRepo).delete(alice);
    }

    @Test
    void createsAndRunsScheduledCampaignsAndSkipsSuspendedOwner() {
        ScheduledCampaignRepository scheduleRepo = Mockito.mock(ScheduledCampaignRepository.class);
        RecruiterContactRepository contactRepo = Mockito.mock(RecruiterContactRepository.class);
        EmailDispatchService dispatchService = Mockito.mock(EmailDispatchService.class);

        MailSchedulerService scheduler = new MailSchedulerService(scheduleRepo, contactRepo, dispatchService);
        when(scheduleRepo.save(any(ScheduledCampaign.class))).thenAnswer(inv -> {
            ScheduledCampaign s = inv.getArgument(0);
            if (s.getId() == null) s.setId(10L);
            return s;
        });

        AppUser activeUser = new AppUser();
        activeUser.setId(2L);
        activeUser.setUsername("user2");
        activeUser.setStatus(AccountStatus.ACTIVE);

        Instant future = Instant.now().plusSeconds(3600);
        LocalDate importDate = LocalDate.of(2026, 12, 7);
        ScheduleResponse created = scheduler.createSchedule(activeUser, new ScheduleRequest(
                "Morning Batch",
                ScheduleTargetMode.FILTERED_PENDING,
                "Delhi NCR",
                "",
                importDate,
                List.of(),
                25,
                2000,
                ScheduleType.ONE_TIME,
                future,
                null,
                null,
                null,
                "Asia/Kolkata",
                true,
                true
        ));
        assertEquals("Morning Batch", created.scheduleName());
        assertEquals(future, created.nextRunAt());
        assertEquals(importDate, created.datewiseimportFilter());
        assertEquals(ScheduleStatus.ACTIVE, created.status());

        // Verify datewiseimport filter limits runNow targets to matching date
        RecruiterContact matchDate = new RecruiterContact();
        matchDate.setId(101L);
        matchDate.setEmail("hr@match.com");
        matchDate.setLocation("Delhi NCR");
        matchDate.setStatus(ContactStatus.PENDING);
        matchDate.setDatewiseimport(importDate);

        RecruiterContact wrongDate = new RecruiterContact();
        wrongDate.setId(102L);
        wrongDate.setEmail("hr@old.com");
        wrongDate.setLocation("Delhi NCR");
        wrongDate.setStatus(ContactStatus.PENDING);
        wrongDate.setDatewiseimport(LocalDate.of(2026, 12, 4));

        ScheduledCampaign savedSchedule = new ScheduledCampaign();
        savedSchedule.setId(10L);
        savedSchedule.setUser(activeUser);
        savedSchedule.setScheduleName("Morning Batch");
        savedSchedule.setTargetMode(ScheduleTargetMode.FILTERED_PENDING);
        savedSchedule.setLocationFilter("Delhi NCR");
        savedSchedule.setDatewiseimportFilter(importDate);
        savedSchedule.setMaxCount(25);
        savedSchedule.setDelayMs(2000);
        savedSchedule.setDryRunOverride(true);

        when(scheduleRepo.findByIdAndUserId(10L, 2L)).thenReturn(Optional.of(savedSchedule));
        when(contactRepo.findByUserIdAndStatusOrderByIdAsc(2L, ContactStatus.PENDING))
                .thenReturn(List.of(matchDate, wrongDate));
        when(dispatchService.tryLockBatch(2L)).thenReturn(true);
        when(dispatchService.executeBatchSync(eq(activeUser), eq(List.of(matchDate)), eq(2000), eq(true)))
                .thenReturn(new EmailDispatchService.BatchRunSummary(1, 1, 0, 0, "Batch finished: 1 sent, 0 failed, 0 skipped."));

        ActionStatusResponse runRes = scheduler.runNow(activeUser, 10L);
        assertTrue(runRes.success());
        verify(dispatchService).executeBatchSync(eq(activeUser), eq(List.of(matchDate)), eq(2000), eq(true));
        assertNotNull(savedSchedule.getLastRunAt());
        assertNotNull(savedSchedule.getLastRunCompletedAt());

        // Suspended owner schedule gets paused instead of dispatching
        AppUser suspendedUser = new AppUser();
        suspendedUser.setId(3L);
        suspendedUser.setUsername("user3");
        suspendedUser.setStatus(AccountStatus.SUSPENDED);

        ScheduledCampaign due = new ScheduledCampaign();
        due.setId(11L);
        due.setUser(suspendedUser);
        due.setScheduleName("Suspended Job");
        due.setScheduleType(ScheduleType.DAILY);
        due.setEnabled(true);
        due.setNextRunAt(Instant.now().minusSeconds(30));

        when(scheduleRepo.findByEnabledTrueAndNextRunAtLessThanEqual(any(Instant.class)))
                .thenReturn(List.of(due));

        scheduler.processDueSchedules();

        assertFalse(due.isEnabled());
        assertEquals(ScheduleStatus.PAUSED, due.getStatus());
        verify(dispatchService, never()).executeBatchSync(eq(suspendedUser), any(), any(), any());
    }
}
