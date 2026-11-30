package com.fixtrack.util;

import com.fixtrack.dto.Dtos.ProductResponse;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Concrete ReportGenerator that formats purchase and repair expenses using StringBuilder and Streams.
 */
public class ExpenseReportGenerator extends ReportGenerator {

    @Override
    public ExpenseReport generate(String reportId, String userEmail,
                                  List<ProductResponse> products, int reportNumber) {
        BigDecimal totalPurchase = products.stream()
                .map(ProductResponse::purchasePrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalRepair = products.stream()
                .map(ProductResponse::totalRepairCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, BigDecimal> repairByCategory = new HashMap<>(
                products.stream().collect(Collectors.groupingBy(
                        p -> p.category().getDisplayLabel(),
                        Collectors.mapping(ProductResponse::totalRepairCost,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)))));

        StringBuilder sb = new StringBuilder();
        sb.append(buildHeader("FixTrack Expense Report", userEmail, reportNumber));
        sb.append("Generated At: ").append(LocalDateTime.now()).append('\n');
        sb.append("Total Products: ").append(products.size()).append('\n');
        sb.append("Total Purchase Spend: INR ").append(totalPurchase).append('\n');
        sb.append("Total Repair Spend: INR ").append(totalRepair).append("\n\n");
        sb.append("Repair Spend by Category:\n");
        if (repairByCategory.isEmpty()) {
            sb.append("  (none)\n");
        } else {
            repairByCategory.forEach((cat, amt) ->
                    sb.append("  - ").append(cat).append(": INR ").append(amt).append('\n'));
        }
        sb.append("\nProduct Breakdown:\n");
        for (ProductResponse p : products) {
            sb.append("  * ").append(p.name())
              .append(" [").append(p.status()).append("]")
              .append(" | Purchase: INR ").append(p.purchasePrice())
              .append(" | Repairs: INR ").append(p.totalRepairCost())
              .append(" (").append(p.repairPercentOfPrice()).append("%)\n");
        }

        return new ExpenseReport(
                reportId,
                userEmail,
                sb.toString(),
                totalPurchase,
                totalRepair,
                repairByCategory,
                reportNumber,
                LocalDateTime.now(),
                Thread.currentThread().getName()
        );
    }
}
