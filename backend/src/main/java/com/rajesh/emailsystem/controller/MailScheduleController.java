package com.rajesh.emailsystem.controller;

import com.rajesh.emailsystem.dto.ActionStatusResponse;
import com.rajesh.emailsystem.dto.ScheduleRequest;
import com.rajesh.emailsystem.dto.ScheduleResponse;
import com.rajesh.emailsystem.model.AppUser;
import com.rajesh.emailsystem.security.CurrentUserService;
import com.rajesh.emailsystem.service.MailSchedulerService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/schedules")
public class MailScheduleController {

    private final MailSchedulerService schedulerService;
    private final CurrentUserService currentUserService;

    public MailScheduleController(MailSchedulerService schedulerService, CurrentUserService currentUserService) {
        this.schedulerService = schedulerService;
        this.currentUserService = currentUserService;
    }

    @GetMapping
    public List<ScheduleResponse> listSchedules() {
        AppUser user = currentUserService.requireCurrentUser();
        return schedulerService.listUserSchedules(user);
    }

    @PostMapping
    public ScheduleResponse createSchedule(@Valid @RequestBody ScheduleRequest request) {
        AppUser user = currentUserService.requireCurrentUser();
        return schedulerService.createSchedule(user, request);
    }

    @PutMapping("/{id}")
    public ScheduleResponse updateSchedule(@PathVariable Long id, @Valid @RequestBody ScheduleRequest request) {
        AppUser user = currentUserService.requireCurrentUser();
        return schedulerService.updateSchedule(user, id, request);
    }

    @PostMapping("/{id}/toggle")
    public ScheduleResponse toggleSchedule(@PathVariable Long id, @RequestParam boolean enabled) {
        AppUser user = currentUserService.requireCurrentUser();
        return schedulerService.toggleSchedule(user, id, enabled);
    }

    @PostMapping("/{id}/run-now")
    public ActionStatusResponse runNow(@PathVariable Long id) {
        AppUser user = currentUserService.requireCurrentUser();
        return schedulerService.runNow(user, id);
    }

    @DeleteMapping("/{id}")
    public ActionStatusResponse deleteSchedule(@PathVariable Long id) {
        AppUser user = currentUserService.requireCurrentUser();
        return schedulerService.deleteSchedule(user, id);
    }
}
