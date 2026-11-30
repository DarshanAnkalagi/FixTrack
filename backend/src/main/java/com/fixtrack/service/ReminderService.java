package com.fixtrack.service;

import com.fixtrack.dto.Dtos.ReminderRunResponse;

public interface ReminderService {
    ReminderRunResponse runReminders(String email);
}
