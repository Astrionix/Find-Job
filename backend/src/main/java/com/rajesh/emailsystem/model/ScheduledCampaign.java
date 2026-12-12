package com.rajesh.emailsystem.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "mail_schedules", indexes = {
        @Index(name = "idx_schedule_due", columnList = "enabled, nextRunAt"),
        @Index(name = "idx_schedule_user", columnList = "user_id")
})
public class ScheduledCampaign {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private AppUser user;

    @NotBlank
    @Column(nullable = false, length = 160)
    private String scheduleName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ScheduleTargetMode targetMode = ScheduleTargetMode.ALL_PENDING;

    @Column(length = 150)
    private String locationFilter;

    @Column(length = 150)
    private String jobCategoryFilter;

    @Column(name = "datewiseimport_filter")
    private LocalDate datewiseimportFilter;

    @Lob
    @Column(columnDefinition = "TEXT")
    private String selectedRecruiterIds;

    private Integer maxCount = 50;

    private Integer delayMs = 3000;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScheduleType scheduleType = ScheduleType.DAILY;

    private Instant scheduledAt;

    @Column(length = 10)
    private String timeOfDay = "09:30";

    @Column(length = 60)
    private String daysOfWeek = "MON,TUE,WED,THU,FRI";

    @Column(length = 100)
    private String cronExpression;

    @Column(length = 60)
    private String zoneId = "Asia/Kolkata";

    private Boolean dryRunOverride;

    private boolean enabled = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ScheduleStatus status = ScheduleStatus.ACTIVE;

    private Instant nextRunAt;

    private Instant lastRunAt;

    private Instant lastRunCompletedAt;

    @Column(length = 1000)
    private String lastRunSummary;

    @Column(nullable = false, updatable = false)
    private Instant createdAt;

    @Column(nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.status == null) this.status = ScheduleStatus.ACTIVE;
        if (this.zoneId == null || this.zoneId.isBlank()) this.zoneId = "Asia/Kolkata";
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public AppUser getUser() {
        return user;
    }

    public void setUser(AppUser user) {
        this.user = user;
    }

    public String getScheduleName() {
        return scheduleName;
    }

    public void setScheduleName(String scheduleName) {
        this.scheduleName = scheduleName;
    }

    public ScheduleTargetMode getTargetMode() {
        return targetMode;
    }

    public void setTargetMode(ScheduleTargetMode targetMode) {
        this.targetMode = targetMode;
    }

    public String getLocationFilter() {
        return locationFilter;
    }

    public void setLocationFilter(String locationFilter) {
        this.locationFilter = locationFilter;
    }

    public String getJobCategoryFilter() {
        return jobCategoryFilter;
    }

    public void setJobCategoryFilter(String jobCategoryFilter) {
        this.jobCategoryFilter = jobCategoryFilter;
    }

    public LocalDate getDatewiseimportFilter() {
        return datewiseimportFilter;
    }

    public void setDatewiseimportFilter(LocalDate datewiseimportFilter) {
        this.datewiseimportFilter = datewiseimportFilter;
    }

    public String getSelectedRecruiterIds() {
        return selectedRecruiterIds;
    }

    public void setSelectedRecruiterIds(String selectedRecruiterIds) {
        this.selectedRecruiterIds = selectedRecruiterIds;
    }

    public Integer getMaxCount() {
        return maxCount;
    }

    public void setMaxCount(Integer maxCount) {
        this.maxCount = maxCount;
    }

    public Integer getDelayMs() {
        return delayMs;
    }

    public void setDelayMs(Integer delayMs) {
        this.delayMs = delayMs;
    }

    public ScheduleType getScheduleType() {
        return scheduleType;
    }

    public void setScheduleType(ScheduleType scheduleType) {
        this.scheduleType = scheduleType;
    }

    public Instant getScheduledAt() {
        return scheduledAt;
    }

    public void setScheduledAt(Instant scheduledAt) {
        this.scheduledAt = scheduledAt;
    }

    public String getTimeOfDay() {
        return timeOfDay;
    }

    public void setTimeOfDay(String timeOfDay) {
        this.timeOfDay = timeOfDay;
    }

    public String getDaysOfWeek() {
        return daysOfWeek;
    }

    public void setDaysOfWeek(String daysOfWeek) {
        this.daysOfWeek = daysOfWeek;
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
    }

    public String getZoneId() {
        return zoneId;
    }

    public void setZoneId(String zoneId) {
        this.zoneId = zoneId;
    }

    public Boolean getDryRunOverride() {
        return dryRunOverride;
    }

    public void setDryRunOverride(Boolean dryRunOverride) {
        this.dryRunOverride = dryRunOverride;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public ScheduleStatus getStatus() {
        return status;
    }

    public void setStatus(ScheduleStatus status) {
        this.status = status;
    }

    public Instant getNextRunAt() {
        return nextRunAt;
    }

    public void setNextRunAt(Instant nextRunAt) {
        this.nextRunAt = nextRunAt;
    }

    public Instant getLastRunAt() {
        return lastRunAt;
    }

    public void setLastRunAt(Instant lastRunAt) {
        this.lastRunAt = lastRunAt;
    }

    public Instant getLastRunCompletedAt() {
        return lastRunCompletedAt;
    }

    public void setLastRunCompletedAt(Instant lastRunCompletedAt) {
        this.lastRunCompletedAt = lastRunCompletedAt;
    }

    public String getLastRunSummary() {
        return lastRunSummary;
    }

    public void setLastRunSummary(String lastRunSummary) {
        this.lastRunSummary = lastRunSummary;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
