package com.fixtrack.controller;

import com.fixtrack.dto.ApiResponse;
import com.fixtrack.dto.Dtos.HealthStatusResponse;
import com.fixtrack.repository.UserRepository;
import com.fixtrack.service.ReceiptStorageService;
import com.fixtrack.service.impl.ReceiptExtractionServiceImpl;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Lightweight readiness endpoint for Render health checks (exposes no secrets).
 */
@RestController
@RequestMapping("/api/health")
public class HealthController {

    private final UserRepository users;
    private final ReceiptStorageService storage;
    private final ReceiptExtractionServiceImpl extractionService;
    private final boolean geminiConfigured;

    public HealthController(UserRepository users,
                            ReceiptStorageService storage,
                            ReceiptExtractionServiceImpl extractionService,
                            @Value("${app.ai.gemini-api-key:}") String geminiKey) {
        this.users = users;
        this.storage = storage;
        this.extractionService = extractionService;
        this.geminiConfigured = geminiKey != null && !geminiKey.isBlank();
    }

    @GetMapping
    public ResponseEntity<ApiResponse<HealthStatusResponse>> health() {
        boolean dbUp;
        try {
            users.count();
            dbUp = true;
        } catch (RuntimeException ex) {
            dbUp = false;
        }
        HealthStatusResponse payload = new HealthStatusResponse(
                dbUp ? "UP" : "DEGRADED",
                dbUp ? "UP" : "DOWN",
                storage.getProviderName(),
                storage.getBucketName(),
                storage.isPersistentCloud(),
                extractionService.isTesseractAvailable(),
                geminiConfigured
        );
        return ResponseEntity.status(dbUp ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .body(ApiResponse.ok(dbUp ? "Healthy" : "Database unreachable", payload));
    }
}
