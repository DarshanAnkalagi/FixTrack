package com.fixtrack.dto;

import com.fixtrack.enumeration.ProductCategory;
import com.fixtrack.enumeration.RepairStatus;
import com.fixtrack.enumeration.SecurityQuestion;
import com.fixtrack.enumeration.WarrantyStatus;
import com.fixtrack.validation.ValidPassword;
import com.fixtrack.validation.ValidWarrantyMonths;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Immutable Java record DTOs separating API contracts from JPA persistence entities.
 */
public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(
            @NotBlank String name,
            @NotBlank @Email String email,
            @NotBlank @ValidPassword String password,
            @NotNull SecurityQuestion securityQuestion,
            @NotBlank @Size(min = 2, max = 100) String securityAnswer) {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password) {}

    public record EmailRequest(
            @NotBlank @Email String email) {}

    public record SecurityQuestionResponse(
            String email,
            String question) {}

    public record VerifySecurityAnswerRequest(
            @NotBlank @Email String email,
            @NotBlank String securityAnswer) {}

    public record ResetSessionResponse(
            String email,
            String resetToken) {}

    public record ResetPasswordRequest(
            @NotBlank @Email String email,
            @NotBlank String resetToken,
            @NotBlank @ValidPassword String newPassword) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @ValidPassword String newPassword) {}

    public record AuthResponse(String token, String name, String email) {}

    public record ProductRequest(
            @NotBlank String name,
            ProductCategory category,
            String brand,
            String model,
            @NotNull @PastOrPresent LocalDate purchaseDate,
            @NotNull @DecimalMin("0.0") BigDecimal purchasePrice,
            @NotNull @ValidWarrantyMonths Integer warrantyMonths,
            Boolean reminderEnabled) {}

    public record ProductResponse(
            Long id,
            String name,
            ProductCategory category,
            String categoryLabel,
            String brand,
            String model,
            LocalDate purchaseDate,
            BigDecimal purchasePrice,
            Integer warrantyMonths,
            LocalDate expiryDate,
            WarrantyStatus status,
            long daysRemaining,
            String remainingText,
            Boolean reminderEnabled,
            BigDecimal totalRepairCost,
            Double repairPercentOfPrice) {}

    public record RepairRequest(
            @NotNull @PastOrPresent LocalDate repairDate,
            @Size(max = 1000) String description,
            String serviceCentre,
            @NotNull @DecimalMin("0.0") BigDecimal cost,
            RepairStatus status) {}

    public record RepairUpdateRequest(
            @NotNull RepairStatus status,
            @PastOrPresent LocalDate repairDate,
            @Size(max = 1000) String description,
            String serviceCentre,
            @DecimalMin("0.0") BigDecimal cost) {}

    public record RepairResponse(
            Long id,
            LocalDate repairDate,
            String description,
            String serviceCentre,
            BigDecimal cost,
            RepairStatus status,
            String statusLabel) {}

    public record ReceiptResponse(
            Long id,
            String originalName,
            String contentType,
            Long size,
            LocalDateTime uploadedAt) {}

    public record DashboardResponse(
            long totalProducts,
            long active,
            long expiringSoon,
            long expired,
            BigDecimal totalPurchase,
            BigDecimal totalRepair,
            List<ProductResponse> topRepairProducts,
            List<ProductResponse> expiringProducts,
            Map<String, BigDecimal> expenseByCategory,
            Set<String> uniqueBrands,
            List<String> recentActivities) {}

    public record ReportStartResponse(String reportId, String status) {}

    public record ExpenseReportResponse(
            String reportId,
            String status,
            String textReport,
            BigDecimal totalPurchase,
            BigDecimal totalRepair,
            Map<String, BigDecimal> repairByCategory,
            int reportCounter,
            LocalDateTime generatedAt) {}

    public record ReminderRunResponse(int processedCount, List<String> messages) {}

    public record ExtractedProductResponse(
            String name,
            ProductCategory category,
            String brand,
            String model,
            LocalDate purchaseDate,
            BigDecimal purchasePrice,
            Integer warrantyMonths,
            String extractionMethod,
            List<String> missingFields,
            String summary) {}

    public record UserStorageUsageResponse(
            long documentCount,
            long maxDocumentsPerUser,
            long usedBytes,
            long maxBytesPerUser,
            long maxFileBytes) {}

    public record AdminUserStorageUsage(
            Long userId,
            String name,
            String email,
            long documentCount,
            long usedBytes) {}

    public record AdminStorageUsageResponse(
            long totalUsers,
            long maxUsers,
            long totalProducts,
            long totalDocuments,
            long totalStorageBytes,
            long maxTotalStorageBytes,
            long remainingStorageBytes,
            double utilizationPercent,
            long maxDocsPerUser,
            long maxFileBytes,
            String storageProvider,
            String bucketName,
            boolean persistentCloudStorage,
            List<AdminUserStorageUsage> users) {}

    public record HealthStatusResponse(
            String status,
            String database,
            String storageProvider,
            String storageBucket,
            boolean persistentCloudStorage,
            boolean tesseractAvailable,
            boolean geminiAiConfigured) {}
}
