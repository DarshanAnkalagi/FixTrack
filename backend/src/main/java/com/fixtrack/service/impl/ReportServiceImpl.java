package com.fixtrack.service.impl;

import com.fixtrack.dto.Dtos.ExpenseReportResponse;
import com.fixtrack.dto.Dtos.ProductResponse;
import com.fixtrack.dto.Dtos.ReportStartResponse;
import com.fixtrack.exception.FixTrackException;
import com.fixtrack.service.ProductService;
import com.fixtrack.service.ReportService;
import com.fixtrack.util.ExpenseReport;
import com.fixtrack.util.ReportCounter;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ReportServiceImpl implements ReportService {

    private final ProductService products;
    private final AsyncReportWorker asyncWorker;
    private final ReportCounter reportCounter;
    private final Map<String, String> reportOwners = new ConcurrentHashMap<>();
    private final Map<String, ExpenseReport> completedReports = new ConcurrentHashMap<>();

    public ReportServiceImpl(ProductService products, AsyncReportWorker asyncWorker, ReportCounter reportCounter) {
        this.products = products;
        this.asyncWorker = asyncWorker;
        this.reportCounter = reportCounter;
    }

    @Override
    @Transactional(readOnly = true)
    public ReportStartResponse startExpenseReport(String email) {
        // Load JPA entities/DTO snapshot inside the transaction before handing off to async thread.
        List<ProductResponse> snapshot = products.list(email);
        String reportId = UUID.randomUUID().toString();
        reportOwners.put(reportId, email);
        asyncWorker.generateAsync(reportId, email, snapshot, completedReports);
        return new ReportStartResponse(reportId, "PENDING");
    }

    @Override
    public ExpenseReportResponse getReport(String email, String reportId) {
        String owner = reportOwners.get(reportId);
        if (owner == null || !owner.equals(email)) {
            throw new FixTrackException(HttpStatus.NOT_FOUND, "Report not found");
        }
        ExpenseReport report = completedReports.get(reportId);
        if (report == null) {
            return new ExpenseReportResponse(
                    reportId,
                    "PENDING",
                    "",
                    BigDecimal.ZERO,
                    BigDecimal.ZERO,
                    Map.of(),
                    reportCounter.getCount(),
                    null
            );
        }
        return new ExpenseReportResponse(
                report.getReportId(),
                "COMPLETED",
                report.getTextReport(),
                report.getTotalPurchase(),
                report.getTotalRepair(),
                report.getRepairByCategory(),
                report.getReportNumber(),
                report.getGeneratedAt()
        );
    }
}
