package com.rajesh.emailsystem.service;

import com.rajesh.emailsystem.dto.*;
import com.rajesh.emailsystem.model.*;
import com.rajesh.emailsystem.repository.AppUserRepository;
import com.rajesh.emailsystem.repository.EmailSendLogRepository;
import com.rajesh.emailsystem.repository.RecruiterContactRepository;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import org.springframework.core.io.FileSystemResource;
import org.springframework.mail.javamail.JavaMailSenderImpl;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

@Service
public class EmailDispatchService {

    private final RecruiterContactRepository contactRepo;
    private final EmailSendLogRepository logRepo;
    private final AppUserRepository userRepo;
    private final TemplateService templateService;
    private final SmtpSettingsService smtpSettingsService;
    private final DynamicMailSenderFactory senderFactory;
    private final ResumeStorageService resumeStorageService;
    private final EmailParserService emailParserService;

    private final ConcurrentHashMap<Long, AtomicBoolean> runningByUser = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, AtomicBoolean> cancelByUser = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<Long, AtomicReference<BatchProgressResponse>> progressByUser = new ConcurrentHashMap<>();

    public EmailDispatchService(
            RecruiterContactRepository contactRepo,
            EmailSendLogRepository logRepo,
            AppUserRepository userRepo,
            TemplateService templateService,
            SmtpSettingsService smtpSettingsService,
            DynamicMailSenderFactory senderFactory,
            ResumeStorageService resumeStorageService,
            EmailParserService emailParserService) {
        this.contactRepo = contactRepo;
        this.logRepo = logRepo;
        this.userRepo = userRepo;
        this.templateService = templateService;
        this.smtpSettingsService = smtpSettingsService;
        this.senderFactory = senderFactory;
        this.resumeStorageService = resumeStorageService;
        this.emailParserService = emailParserService;
    }

    private AtomicBoolean runningFlag(Long userId) {
        return runningByUser.computeIfAbsent(userId, k -> new AtomicBoolean(false));
    }

    private AtomicBoolean cancelFlag(Long userId) {
        return cancelByUser.computeIfAbsent(userId, k -> new AtomicBoolean(false));
    }

    private AtomicReference<BatchProgressResponse> progressRef(Long userId) {
        return progressByUser.computeIfAbsent(userId, k -> new AtomicReference<>(
                new BatchProgressResponse(false, false, true, 0, 0, 0, 0, "", "Idle", null, null)
        ));
    }

    public BatchProgressResponse getProgress(Long userId) {
        return progressRef(userId).get();
    }

    public ActionStatusResponse requestCancel(Long userId) {
        if (!runningFlag(userId).get()) {
            return new ActionStatusResponse(false, "No active batch is currently running.");
        }
        cancelFlag(userId).set(true);
        AtomicReference<BatchProgressResponse> ref = progressRef(userId);
        BatchProgressResponse curr = ref.get();
        ref.set(new BatchProgressResponse(
                curr.running(), true, curr.dryRun(), curr.total(), curr.processed(),
                curr.sentCount(), curr.failedCount(), curr.currentRecipient(),
                "Cancellation requested...", curr.startedAt(), curr.finishedAt()
        ));
        return new ActionStatusResponse(true, "Cancellation requested.");
    }

    public List<RecruiterContact> resolveBatchTargets(AppUser user, SendBatchRequest request) {
        List<RecruiterContact> targets;
        if (request.sendAllPending()) {
            targets = contactRepo.findByUserIdAndStatusOrderByIdAsc(user.getId(), ContactStatus.PENDING);
        } else if (request.recruiterIds() != null && !request.recruiterIds().isEmpty()) {
            targets = contactRepo.findByUserIdAndIdIn(user.getId(), request.recruiterIds());
        } else {
            targets = List.of();
        }

        if (request.maxCount() != null && request.maxCount() > 0 && targets.size() > request.maxCount()) {
            return targets.subList(0, request.maxCount());
        }
        return targets;
    }

    public boolean tryLockBatch(Long userId) {
        return runningFlag(userId).compareAndSet(false, true);
    }

    public void releaseBatchLock(Long userId) {
        runningFlag(userId).set(false);
    }

    @Async("emailTaskExecutor")
    public void executeBatchAsync(AppUser user, List<RecruiterContact> targets, Integer delayMsOverride, Boolean dryRunOverride) {
        executeBatchSync(user, targets, delayMsOverride, dryRunOverride);
    }

    public BatchRunSummary executeBatchSync(
            AppUser user,
            List<RecruiterContact> targets,
            Integer delayMsOverride,
            Boolean dryRunOverride) {

        Long userId = user.getId();
        AtomicBoolean cancelRequested = cancelFlag(userId);
        AtomicReference<BatchProgressResponse> pRef = progressRef(userId);

        cancelRequested.set(false);
        Instant startedAt = Instant.now();

        AppUser freshUser = userRepo.findById(userId).orElse(user);
        if (freshUser.getStatus() == AccountStatus.SUSPENDED) {
            releaseBatchLock(userId);
            pRef.set(new BatchProgressResponse(false, false, true, targets.size(), 0, 0, targets.size(),
                    "", "Aborted: Account is suspended.", startedAt, Instant.now()));
            return new BatchRunSummary(targets.size(), 0, 0, targets.size(), "Aborted: Account is suspended.");
        }

        SmtpSettings settings = smtpSettingsService.getOrCreateEntity(freshUser);
        boolean dryRun = dryRunOverride != null ? dryRunOverride : settings.isDryRunMode();
        int delayMs = delayMsOverride != null && delayMsOverride >= 0
                ? delayMsOverride
                : settings.getDelayBetweenEmailsMs();

        EmailTemplateConfig template = templateService.getOrCreateTemplate(freshUser);
        Optional<FileSystemResource> resumeOpt = template.isAttachResume()
                ? resumeStorageService.getResumeResource(userId)
                : Optional.empty();
        String attachmentName = resumeOpt.map(FileSystemResource::getFilename).orElse(null);

        JavaMailSenderImpl mailSender = dryRun ? null : senderFactory.createMailSender(settings);

        int total = targets.size();
        int processed = 0;
        int sentCount = 0;
        int failedCount = 0;
        int skippedCount = 0;

        pRef.set(new BatchProgressResponse(
                true, false, dryRun, total, 0, 0, 0, "", "Starting batch...", startedAt, null
        ));

        try {
            if (!dryRun && (settings.getUsername() == null || settings.getUsername().isBlank()
                    || settings.getPassword() == null || settings.getPassword().isBlank())) {
                String msg = "Aborted: SMTP username or App Password is not configured.";
                pRef.set(new BatchProgressResponse(
                        false, false, false, total, 0, 0, total, "", msg, startedAt, Instant.now()
                ));
                return new BatchRunSummary(total, 0, total, 0, msg);
            }

            for (RecruiterContact contact : targets) {
                if (cancelRequested.get()) {
                    String msg = "Batch cancelled by user.";
                    pRef.set(new BatchProgressResponse(
                            false, true, dryRun, total, processed, sentCount, failedCount, "",
                            msg, startedAt, Instant.now()
                    ));
                    return new BatchRunSummary(total, sentCount, failedCount, skippedCount, msg);
                }

                pRef.set(new BatchProgressResponse(
                        true, false, dryRun, total, processed, sentCount, failedCount,
                        contact.getEmail(), "Processing " + contact.getEmail(), startedAt, null
                ));

                if (emailParserService.isBlockedEmail(contact.getEmail(), settings.getBlockedDomains(), freshUser)) {
                    contact.setStatus(ContactStatus.SKIPPED);
                    contact.setErrorMessage("Blocked: excluded/current company domain after @");
                    contactRepo.save(contact);
                    processed++;
                    skippedCount++;
                    pRef.set(new BatchProgressResponse(
                            true, cancelRequested.get(), dryRun, total, processed, sentCount, failedCount,
                            contact.getEmail(), "Skipped blocked address: " + contact.getEmail(),
                            startedAt, null
                    ));
                    continue;
                }

                PreviewResponse rendered = templateService.renderForContact(contact, template);
                boolean ok = sendSingleInternal(
                        freshUser, contact, rendered, attachmentName, resumeOpt.orElse(null),
                        dryRun, settings, mailSender
                );

                processed++;
                if (ok) {
                    sentCount++;
                } else {
                    failedCount++;
                }

                pRef.set(new BatchProgressResponse(
                        true, cancelRequested.get(), dryRun, total, processed, sentCount, failedCount,
                        contact.getEmail(),
                        (ok ? (dryRun ? "Simulated: " : "Sent: ") : "Failed: ") + contact.getEmail(),
                        startedAt, null
                ));

                if (processed < total && delayMs > 0 && !cancelRequested.get()) {
                    Thread.sleep(dryRun ? Math.min(delayMs, 300) : delayMs);
                }
            }

            String summary = (dryRun ? "Simulated: " : "Sent: ") + sentCount
                    + ", Failed: " + failedCount
                    + (skippedCount > 0 ? ", Skipped: " + skippedCount : "");
            pRef.set(new BatchProgressResponse(
                    false, cancelRequested.get(), dryRun, total, processed, sentCount, failedCount,
                    "", "Batch finished. " + summary, startedAt, Instant.now()
            ));
            return new BatchRunSummary(total, sentCount, failedCount, skippedCount, summary);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            pRef.set(new BatchProgressResponse(
                    false, true, dryRun, total, processed, sentCount, failedCount,
                    "", "Batch interrupted.", startedAt, Instant.now()
            ));
            return new BatchRunSummary(total, sentCount, failedCount, skippedCount, "Batch interrupted.");
        } finally {
            releaseBatchLock(userId);
        }
    }

    public ActionStatusResponse sendTestEmail(AppUser user, SendTestEmailRequest request) {
        if (user.getStatus() == AccountStatus.SUSPENDED) {
            return new ActionStatusResponse(false, "Account is suspended. Cannot send test email.");
        }
        SmtpSettings settings = smtpSettingsService.getOrCreateEntity(user);
        if (emailParserService.isBlockedEmail(request.testRecipientEmail(), settings.getBlockedDomains(), user)) {
            return new ActionStatusResponse(false,
                    "Blocked: Sending test mail to " + request.testRecipientEmail()
                            + " is disabled (current company / excluded domain).");
        }
        EmailTemplateConfig template = templateService.getOrCreateTemplate(user);

        RecruiterContact sample = new RecruiterContact();
        sample.setEmail(request.testRecipientEmail().trim());
        sample.setFirstName(request.sampleFirstName() != null && !request.sampleFirstName().isBlank()
                ? request.sampleFirstName().trim() : "Shubham");
        sample.setCompanyName(request.sampleCompanyName() != null && !request.sampleCompanyName().isBlank()
                ? request.sampleCompanyName().trim() : "I-qode.com");

        PreviewResponse rendered = templateService.renderForContact(sample, template);
        Optional<FileSystemResource> resumeOpt = template.isAttachResume()
                ? resumeStorageService.getResumeResource(user.getId())
                : Optional.empty();
        String attachmentName = resumeOpt.map(FileSystemResource::getFilename).orElse(null);

        if (settings.isDryRunMode()) {
            saveLog(user, rendered, attachmentName, "SIMULATED", null);
            return new ActionStatusResponse(true,
                    "Dry-Run Mode is ON: Test email logged as SIMULATED for " + sample.getEmail()
                            + (attachmentName != null ? " (attachment: " + attachmentName + ")" : ""));
        }

        if (settings.getUsername() == null || settings.getUsername().isBlank()
                || settings.getPassword() == null || settings.getPassword().isBlank()) {
            return new ActionStatusResponse(false, "Please configure your SMTP username and App Password first.");
        }

        try {
            JavaMailSenderImpl mailSender = senderFactory.createMailSender(settings);
            dispatchMimeMessage(user, mailSender, settings, rendered, resumeOpt.orElse(null));
            saveLog(user, rendered, attachmentName, "SENT", null);
            return new ActionStatusResponse(true, "Test email sent successfully to " + sample.getEmail());
        } catch (Exception ex) {
            saveLog(user, rendered, attachmentName, "FAILED", ex.getMessage());
            return new ActionStatusResponse(false, "Failed to send test email: " + ex.getMessage());
        }
    }

    private boolean sendSingleInternal(
            AppUser user,
            RecruiterContact contact,
            PreviewResponse rendered,
            String attachmentName,
            FileSystemResource resumeResource,
            boolean dryRun,
            SmtpSettings settings,
            JavaMailSenderImpl mailSender) {

        if (emailParserService.isBlockedEmail(contact.getEmail(), settings.getBlockedDomains(), user)) {
            contact.setStatus(ContactStatus.SKIPPED);
            contact.setErrorMessage("Blocked: excluded/current company domain after @");
            contactRepo.save(contact);
            return false;
        }

        if (dryRun) {
            contact.setStatus(ContactStatus.SENT);
            contact.setLastSentAt(Instant.now());
            contact.setErrorMessage("Dry-run simulated");
            contactRepo.save(contact);
            saveLog(user, rendered, attachmentName, "SIMULATED", null);
            return true;
        }

        try {
            dispatchMimeMessage(user, mailSender, settings, rendered, resumeResource);
            contact.setStatus(ContactStatus.SENT);
            contact.setLastSentAt(Instant.now());
            contact.setErrorMessage(null);
            contactRepo.save(contact);
            saveLog(user, rendered, attachmentName, "SENT", null);
            return true;
        } catch (Exception ex) {
            String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
            if (msg.length() > 950) {
                msg = msg.substring(0, 950);
            }
            contact.setStatus(ContactStatus.FAILED);
            contact.setErrorMessage(msg);
            contactRepo.save(contact);
            saveLog(user, rendered, attachmentName, "FAILED", msg);
            return false;
        }
    }

    private void dispatchMimeMessage(
            AppUser user,
            JavaMailSenderImpl mailSender,
            SmtpSettings settings,
            PreviewResponse rendered,
            FileSystemResource resumeResource) throws Exception {

        if (emailParserService.isBlockedEmail(rendered.recipientEmail(), settings.getBlockedDomains(), user)) {
            throw new IllegalStateException("Skipped blocked/current-company domain for recipient: " + rendered.recipientEmail());
        }

        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(
                message, resumeResource != null, StandardCharsets.UTF_8.name());

        String defaultName = user.getFullName() != null && !user.getFullName().isBlank()
                ? user.getFullName()
                : "Rajesh Kumar Chaudhari";
        String displayName = (settings.getSenderDisplayName() != null && !settings.getSenderDisplayName().isBlank())
                ? settings.getSenderDisplayName()
                : defaultName;

        InternetAddress fromAddress = new InternetAddress(
                settings.getUsername(), displayName, StandardCharsets.UTF_8.name());
        helper.setFrom(fromAddress);
        helper.setReplyTo(fromAddress);
        helper.setTo(rendered.recipientEmail());
        helper.setSubject(rendered.subject());
        helper.setText(rendered.body(), false);

        if (resumeResource != null && resumeResource.exists()) {
            String fileName = resumeResource.getFilename() != null ? resumeResource.getFilename() : "Resume.pdf";
            helper.addAttachment(fileName, resumeResource);
        }

        mailSender.send(message);
    }

    private void saveLog(AppUser user, PreviewResponse rendered, String attachmentName, String status, String error) {
        EmailSendLog log = new EmailSendLog();
        log.setUser(user);
        log.setRecipientEmail(rendered.recipientEmail());
        log.setRecipientName(rendered.resolvedName());
        log.setCompanyName(rendered.resolvedCompany());
        log.setSubject(rendered.subject());
        log.setRenderedBody(rendered.body());
        log.setAttachmentName(attachmentName);
        log.setStatus(status);
        log.setErrorMessage(error);
        log.setSentAt(Instant.now());
        logRepo.save(log);
    }

    public record BatchRunSummary(int total, int sent, int failed, int skipped, String summaryMessage) {
    }
}
