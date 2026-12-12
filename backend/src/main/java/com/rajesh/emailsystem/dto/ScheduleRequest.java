package com.rajesh.emailsystem.dto;

import com.rajesh.emailsystem.model.ScheduleTargetMode;
import com.rajesh.emailsystem.model.ScheduleType;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record ScheduleRequest(
        @NotBlank String scheduleName,
        ScheduleTargetMode targetMode,
        String locationFilter,
        String jobCategoryFilter,
        LocalDate datewiseimportFilter,
        List<Long> selectedRecruiterIds,
        Integer maxCount,
        Integer delayMs,
        ScheduleType scheduleType,
        Instant scheduledAt,
        String timeOfDay,
        String daysOfWeek,
        String cronExpression,
        String zoneId,
        Boolean dryRunOverride,
        Boolean enabled
) {
}
