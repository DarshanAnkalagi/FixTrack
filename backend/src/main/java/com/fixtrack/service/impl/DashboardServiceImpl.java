package com.fixtrack.service.impl;

import com.fixtrack.dto.Dtos.DashboardResponse;
import com.fixtrack.dto.Dtos.ProductResponse;
import com.fixtrack.enumeration.WarrantyStatus;
import com.fixtrack.service.DashboardService;
import com.fixtrack.service.ProductService;
import com.fixtrack.util.ActivityLog;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DashboardServiceImpl implements DashboardService {

    private final ProductService products;
    private final ActivityLog activityLog;

    public DashboardServiceImpl(ProductService products, ActivityLog activityLog) {
        this.products = products;
        this.activityLog = activityLog;
    }

    @Override
    @Transactional(readOnly = true)
    public DashboardResponse build(String email) {
        List<ProductResponse> all = products.list(email);

        BigDecimal totalPurchase = all.stream()
                .map(ProductResponse::purchasePrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalRepair = all.stream()
                .map(ProductResponse::totalRepairCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        List<ProductResponse> topRepair = all.stream()
                .filter(p -> p.totalRepairCost().signum() > 0)
                .sorted(Comparator.comparing(ProductResponse::totalRepairCost).reversed())
                .limit(5)
                .toList();

        List<ProductResponse> expiring = all.stream()
                .filter(p -> p.status() == WarrantyStatus.EXPIRING_SOON)
                .sorted(Comparator.comparingLong(ProductResponse::daysRemaining))
                .toList();

        // HashMap: repair expense grouped by ProductCategory display label
        Map<String, BigDecimal> expenseByCategory = new HashMap<>(
                all.stream().collect(Collectors.groupingBy(
                        ProductResponse::categoryLabel,
                        Collectors.mapping(ProductResponse::totalRepairCost,
                                Collectors.reducing(BigDecimal.ZERO, BigDecimal::add)))));

        // HashSet: unique non-blank brands owned by the user
        Set<String> uniqueBrands = all.stream()
                .map(ProductResponse::brand)
                .filter(b -> b != null && !b.isBlank())
                .collect(Collectors.toCollection(HashSet::new));

        return new DashboardResponse(
                all.size(),
                countByStatus(all, WarrantyStatus.ACTIVE),
                countByStatus(all, WarrantyStatus.EXPIRING_SOON),
                countByStatus(all, WarrantyStatus.EXPIRED),
                totalPurchase,
                totalRepair,
                topRepair,
                expiring,
                expenseByCategory,
                uniqueBrands,
                activityLog.recent(email)
        );
    }

    private long countByStatus(List<ProductResponse> list, WarrantyStatus status) {
        return list.stream().filter(p -> p.status() == status).count();
    }
}
