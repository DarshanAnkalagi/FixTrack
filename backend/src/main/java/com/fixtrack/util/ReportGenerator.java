package com.fixtrack.util;

import com.fixtrack.dto.Dtos.ProductResponse;
import java.util.List;

/**
 * Abstract base class defining the template for generating user reports.
 */
public abstract class ReportGenerator {

    public abstract ExpenseReport generate(String reportId, String userEmail,
                                           List<ProductResponse> products, int reportNumber);

    protected String buildHeader(String title, String userEmail, int reportNumber) {
        return "=== " + title + " ===\nUser: " + userEmail + "\nReport #: " + reportNumber + "\n";
    }
}
