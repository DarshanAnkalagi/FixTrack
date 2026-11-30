package com.fixtrack.service;

import com.fixtrack.dto.Dtos.ExpenseReportResponse;
import com.fixtrack.dto.Dtos.ReportStartResponse;

public interface ReportService {
    ReportStartResponse startExpenseReport(String email);
    ExpenseReportResponse getReport(String email, String reportId);
}
