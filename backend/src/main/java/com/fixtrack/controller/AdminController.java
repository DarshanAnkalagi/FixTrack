package com.fixtrack.controller;

import com.fixtrack.dto.ApiResponse;
import com.fixtrack.dto.Dtos.AdminStorageUsageResponse;
import com.fixtrack.exception.FixTrackException;
import com.fixtrack.service.AdminMonitoringService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Administrator-only storage and capacity monitoring endpoint.
 * Protected by constant-time comparison against ADMIN_MONITOR_KEY (X-Admin-Key header).
 */
@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminMonitoringService monitoringService;
    private final String monitorKey;

    public AdminController(AdminMonitoringService monitoringService,
                           @Value("${app.admin.monitor-key:}") String monitorKey) {
        this.monitoringService = monitoringService;
        this.monitorKey = monitorKey == null ? "" : monitorKey.trim();
    }

    @GetMapping("/storage-usage")
    public ApiResponse<AdminStorageUsageResponse> storageUsage(
            @RequestHeader(value = "X-Admin-Key", required = false) String providedKey) {
        if (monitorKey.isBlank()) {
            throw new FixTrackException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Admin monitoring key is not configured on the server");
        }
        if (providedKey == null || !constantTimeEquals(monitorKey, providedKey.trim())) {
            throw new FixTrackException(HttpStatus.UNAUTHORIZED, "Invalid or missing admin monitoring key");
        }
        return ApiResponse.ok(monitoringService.getStorageUsage());
    }

    private static boolean constantTimeEquals(String expected, String actual) {
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );
    }
}
