package com.fixtrack.util;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Expense report model implementing Serializable so reports can be written/read
 * via ObjectOutputStream / ObjectInputStream (demonstrated in SerializationDemo).
 */
public class ExpenseReport implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String reportId;
    private final String userEmail;
    private final String textReport;
    private final BigDecimal totalPurchase;
    private final BigDecimal totalRepair;
    private final Map<String, BigDecimal> repairByCategory;
    private final int reportNumber;
    private final LocalDateTime generatedAt;

    // Excluded from Java binary serialization because it is runtime-only context.
    private transient String runtimeThreadName;

    public ExpenseReport(String reportId, String userEmail, String textReport,
                         BigDecimal totalPurchase, BigDecimal totalRepair,
                         Map<String, BigDecimal> repairByCategory,
                         int reportNumber, LocalDateTime generatedAt,
                         String runtimeThreadName) {
        this.reportId = reportId;
        this.userEmail = userEmail;
        this.textReport = textReport;
        this.totalPurchase = totalPurchase;
        this.totalRepair = totalRepair;
        this.repairByCategory = new LinkedHashMap<>(repairByCategory);
        this.reportNumber = reportNumber;
        this.generatedAt = generatedAt;
        this.runtimeThreadName = runtimeThreadName;
    }

    public String getReportId() { return reportId; }
    public String getUserEmail() { return userEmail; }
    public String getTextReport() { return textReport; }
    public BigDecimal getTotalPurchase() { return totalPurchase; }
    public BigDecimal getTotalRepair() { return totalRepair; }
    public Map<String, BigDecimal> getRepairByCategory() { return repairByCategory; }
    public int getReportNumber() { return reportNumber; }
    public LocalDateTime getGeneratedAt() { return generatedAt; }
    public String getRuntimeThreadName() { return runtimeThreadName; }
}
