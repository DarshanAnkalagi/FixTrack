package com.fixtrack.controller;

import com.fixtrack.dto.ApiResponse;
import com.fixtrack.dto.Dtos.ExpenseReportResponse;
import com.fixtrack.dto.Dtos.ReportStartResponse;
import com.fixtrack.service.ReportService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/expenses")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public ApiResponse<ReportStartResponse> startExpensesReport(Authentication auth) {
        return ApiResponse.ok("Expense report generation started", reportService.startExpenseReport(auth.getName()));
    }

    @GetMapping("/{id}")
    public ApiResponse<ExpenseReportResponse> getReport(Authentication auth, @PathVariable String id) {
        return ApiResponse.ok(reportService.getReport(auth.getName(), id));
    }
}
