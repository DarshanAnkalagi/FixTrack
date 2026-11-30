package com.fixtrack.service.impl;

import com.fixtrack.dto.Dtos.ProductResponse;
import com.fixtrack.util.ActivityLog;
import com.fixtrack.util.ExpenseReport;
import com.fixtrack.util.ExpenseReportGenerator;
import com.fixtrack.util.ReportCounter;
import com.fixtrack.util.ReportGenerator;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import java.util.List;
import java.util.Map;

/**
 * Separate Spring bean so {@code @Async} runs on the configured ThreadPoolTaskExecutor proxy.
 */
@Component
public class AsyncReportWorker {

    private final ReportCounter reportCounter;
    private final ActivityLog activityLog;
    private final ReportGenerator reportGenerator = new ExpenseReportGenerator();

    public AsyncReportWorker(ReportCounter reportCounter, ActivityLog activityLog) {
        this.reportCounter = reportCounter;
        this.activityLog = activityLog;
    }

    @Async("fixtrackTaskExecutor")
    public void generateAsync(String reportId, String email, List<ProductResponse> snapshot,
                              Map<String, ExpenseReport> store) {
        int number = reportCounter.incrementAndGet();
        ExpenseReport report = reportGenerator.generate(reportId, email, snapshot, number);
        store.put(reportId, report);
        activityLog.record(email, "Generated expense report #" + number);
    }
}
