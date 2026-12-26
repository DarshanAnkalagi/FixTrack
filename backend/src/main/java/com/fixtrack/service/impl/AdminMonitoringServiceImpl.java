package com.fixtrack.service.impl;

import com.fixtrack.dto.Dtos.AdminStorageUsageResponse;
import com.fixtrack.dto.Dtos.AdminUserStorageUsage;
import com.fixtrack.repository.ProductRepository;
import com.fixtrack.repository.ReceiptRepository;
import com.fixtrack.repository.UserRepository;
import com.fixtrack.service.AdminMonitoringService;
import com.fixtrack.service.ReceiptStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class AdminMonitoringServiceImpl implements AdminMonitoringService {

    private final UserRepository users;
    private final ProductRepository products;
    private final ReceiptRepository receipts;
    private final ReceiptStorageService storage;
    private final long maxUsers;
    private final long maxDocsPerUser;
    private final long maxFileBytes;
    private final long maxTotalStorageBytes;

    public AdminMonitoringServiceImpl(
            UserRepository users,
            ProductRepository products,
            ReceiptRepository receipts,
            ReceiptStorageService storage,
            @Value("${app.limits.max-users:100}") long maxUsers,
            @Value("${app.limits.max-docs-per-user:20}") long maxDocsPerUser,
            @Value("${app.limits.max-file-bytes:2097152}") long maxFileBytes,
            @Value("${app.limits.max-total-storage-bytes:2147483648}") long maxTotalStorageBytes) {
        this.users = users;
        this.products = products;
        this.receipts = receipts;
        this.storage = storage;
        this.maxUsers = maxUsers;
        this.maxDocsPerUser = maxDocsPerUser;
        this.maxFileBytes = maxFileBytes;
        this.maxTotalStorageBytes = maxTotalStorageBytes;
    }

    @Override
    @Transactional(readOnly = true)
    public AdminStorageUsageResponse getStorageUsage() {
        long totalUsers = users.count();
        long totalProducts = products.count();
        long totalDocs = receipts.count();
        long totalBytes = receipts.sumTotalSize();
        long remaining = Math.max(0L, maxTotalStorageBytes - totalBytes);
        double pct = maxTotalStorageBytes > 0
                ? Math.round((totalBytes * 1000.0) / maxTotalStorageBytes) / 10.0
                : 0.0;

        List<AdminUserStorageUsage> perUser = receipts.summarizeUsageByUser().stream()
                .map(p -> new AdminUserStorageUsage(
                        p.getUserId(),
                        p.getName(),
                        p.getEmail(),
                        p.getDocumentCount(),
                        p.getUsedBytes()))
                .toList();

        return new AdminStorageUsageResponse(
                totalUsers,
                maxUsers,
                totalProducts,
                totalDocs,
                totalBytes,
                maxTotalStorageBytes,
                remaining,
                pct,
                maxDocsPerUser,
                maxFileBytes,
                storage.getProviderName(),
                storage.getBucketName(),
                storage.isPersistentCloud(),
                perUser
        );
    }
}
