package com.fixtrack.controller;

import com.fixtrack.dto.ApiResponse;
import com.fixtrack.dto.Dtos.ReminderRunResponse;
import com.fixtrack.service.ReminderService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reminders")
public class ReminderController {

    private final ReminderService reminderService;

    public ReminderController(ReminderService reminderService) {
        this.reminderService = reminderService;
    }

    @PostMapping("/run")
    public ApiResponse<ReminderRunResponse> run(Authentication auth) {
        return ApiResponse.ok("Reminders processed", reminderService.runReminders(auth.getName()));
    }
}
