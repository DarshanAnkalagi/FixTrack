package com.fixtrack.service.impl;

import com.fixtrack.dto.Dtos.ProductResponse;
import com.fixtrack.dto.Dtos.ReminderRunResponse;
import com.fixtrack.enumeration.WarrantyStatus;
import com.fixtrack.service.ProductService;
import com.fixtrack.service.ReminderService;
import com.fixtrack.util.ActivityLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Processes expiring-warranty reminders in parallel using CompletableFuture and the shared Executor.
 * Only logs and records reminders locally (no external email service).
 */
@Service
public class ReminderServiceImpl implements ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderServiceImpl.class);

    private final ProductService products;
    private final Executor executor;
    private final ActivityLog activityLog;

    public ReminderServiceImpl(ProductService products,
                               @Qualifier("fixtrackTaskExecutor") Executor executor,
                               ActivityLog activityLog) {
        this.products = products;
        this.executor = executor;
        this.activityLog = activityLog;
    }

    @Override
    @Transactional(readOnly = true)
    public ReminderRunResponse runReminders(String email) {
        List<ProductResponse> due = products.list(email).stream()
                .filter(p -> Boolean.TRUE.equals(p.reminderEnabled()))
                .filter(p -> p.status() == WarrantyStatus.EXPIRING_SOON)
                .toList();

        List<CompletableFuture<String>> futures = due.stream()
                .map(p -> CompletableFuture.supplyAsync(() -> {
                    String msg = "Reminder for " + p.name() + " (" + p.remainingText()
                            + " left, expires " + p.expiryDate() + ") [" + Thread.currentThread().getName() + "]";
                    log.info("[FixTrack Reminder] user={} -> {}", email, msg);
                    return msg;
                }, executor))
                .toList();

        List<String> messages = futures.stream()
                .map(CompletableFuture::join)
                .toList();

        activityLog.record(email, "Processed " + messages.size() + " warranty reminder(s)");
        return new ReminderRunResponse(messages.size(), messages);
    }
}
