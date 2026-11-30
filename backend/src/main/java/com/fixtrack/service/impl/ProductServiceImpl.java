package com.fixtrack.service.impl;

import com.fixtrack.dto.Dtos.ProductRequest;
import com.fixtrack.dto.Dtos.ProductResponse;
import com.fixtrack.entity.Product;
import com.fixtrack.entity.Repair;
import com.fixtrack.entity.User;
import com.fixtrack.entity.Warranty;
import com.fixtrack.enumeration.ProductCategory;
import com.fixtrack.enumeration.WarrantyStatus;
import com.fixtrack.exception.FixTrackException;
import com.fixtrack.exception.InvalidWarrantyException;
import com.fixtrack.exception.ProductNotFoundException;
import com.fixtrack.repository.ProductRepository;
import com.fixtrack.repository.UserRepository;
import com.fixtrack.service.ProductService;
import com.fixtrack.service.ReceiptService;
import com.fixtrack.service.WarrantyService;
import com.fixtrack.util.ActivityLog;
import com.fixtrack.util.DateUtil;
import com.fixtrack.util.ProductComparators;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
public class ProductServiceImpl implements ProductService {

    private final ProductRepository products;
    private final UserRepository users;
    private final ReceiptService receipts;
    private final WarrantyService warrantyService;
    private final ActivityLog activityLog;

    public ProductServiceImpl(ProductRepository products, UserRepository users,
                              ReceiptService receipts, WarrantyService warrantyService,
                              ActivityLog activityLog) {
        this.products = products;
        this.users = users;
        this.receipts = receipts;
        this.warrantyService = warrantyService;
        this.activityLog = activityLog;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> list(String email) {
        return list(email, null, null, "newest");
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProductResponse> list(String email, WarrantyStatus status, ProductCategory category, String sort) {
        LocalDate today = LocalDate.now();
        Comparator<Product> comparator = resolveComparator(sort);

        return products.findByOwnerEmailOrderByIdDesc(email).stream()
                .filter(p -> category == null || p.getCategory() == category)
                .sorted(comparator)
                .map(p -> toResponse(p, today))
                .filter(r -> status == null || r.status() == status)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ProductResponse get(String email, Long id) {
        return toResponse(findOwned(email, id), LocalDate.now());
    }

    @Override
    @Transactional
    public ProductResponse create(String email, ProductRequest request) {
        User owner = users.findByEmail(email)
                .orElseThrow(() -> new FixTrackException(HttpStatus.UNAUTHORIZED, "User not found"));
        Product product = new Product();
        product.setOwner(owner);
        apply(product, request);
        Product saved = products.save(product);
        activityLog.record(email, "Added product: " + saved.getName());
        return toResponse(saved, LocalDate.now());
    }

    @Override
    @Transactional
    public ProductResponse update(String email, Long id, ProductRequest request) {
        Product product = findOwned(email, id);
        apply(product, request);
        activityLog.record(email, "Updated product: " + product.getName());
        return toResponse(product, LocalDate.now());
    }

    @Override
    @Transactional
    public void delete(String email, Long id) {
        Product product = findOwned(email, id);
        String name = product.getName();
        receipts.deleteFiles(product);
        products.delete(product);
        activityLog.record(email, "Deleted product: " + name);
    }

    @Override
    @Transactional(readOnly = true)
    public Product findOwned(String email, Long id) {
        return products.findByIdAndOwnerEmail(id, email)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    private void apply(Product p, ProductRequest r) {
        if (r.warrantyMonths() == null || r.warrantyMonths() < 0) {
            throw new InvalidWarrantyException("Warranty months must be 0 or greater");
        }
        p.setName(r.name().trim());
        p.setCategory(r.category() == null ? ProductCategory.OTHER : r.category());
        p.setBrand(r.brand());
        p.setModel(r.model());
        p.setPurchaseDate(r.purchaseDate());
        p.setPurchasePrice(r.purchasePrice());
        p.setReminderEnabled(r.reminderEnabled() == null ? Boolean.TRUE : r.reminderEnabled());

        Warranty w = p.getWarranty();
        if (w == null) {
            w = new Warranty();
            w.setProduct(p);
            p.setWarranty(w);
        }
        w.setDurationMonths(r.warrantyMonths());
        w.setExpiryDate(warrantyService.calculateExpiry(r.purchaseDate(), r.warrantyMonths()));
    }

    private Comparator<Product> resolveComparator(String sort) {
        if (sort == null || sort.isBlank() || "newest".equalsIgnoreCase(sort)) {
            return Comparator.comparing(Product::getId, Comparator.nullsLast(Comparator.reverseOrder()));
        }
        return switch (sort.toLowerCase()) {
            case "purchasedate", "purchase_date" -> ProductComparators.BY_PURCHASE_DATE_DESC;
            case "purchasedate_asc" -> Product::compareTo;
            case "price" -> ProductComparators.BY_PRICE_DESC;
            case "repaircost", "repair_cost" -> ProductComparators.BY_REPAIR_COST_DESC;
            default -> Comparator.comparing(Product::getId, Comparator.nullsLast(Comparator.reverseOrder()));
        };
    }

    @Override
    public ProductResponse toResponse(Product p, LocalDate today) {
        Warranty w = p.getWarranty();
        LocalDate expiry = w == null ? p.getPurchaseDate() : w.getExpiryDate();
        Integer months = w == null ? 0 : w.getDurationMonths();

        long rawDays = DateUtil.daysBetween(today, expiry);
        WarrantyStatus status = warrantyService.computeStatus(expiry, today);
        long daysRemaining = Math.max(rawDays, 0L);
        String remainingText = DateUtil.formatRemainingPeriod(today, expiry);

        BigDecimal repairTotal = p.getRepairs().stream()
                .map(Repair::getCost)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        double pct = p.getPurchasePrice().signum() > 0
                ? repairTotal.multiply(BigDecimal.valueOf(100))
                        .divide(p.getPurchasePrice(), 1, RoundingMode.HALF_UP)
                        .doubleValue()
                : 0.0;

        ProductCategory cat = p.getCategory() == null ? ProductCategory.OTHER : p.getCategory();
        return new ProductResponse(
                p.getId(),
                p.getName(),
                cat,
                cat.getDisplayLabel(),
                p.getBrand(),
                p.getModel(),
                p.getPurchaseDate(),
                p.getPurchasePrice(),
                months,
                expiry,
                status,
                daysRemaining,
                remainingText,
                p.getReminderEnabled(),
                repairTotal,
                Double.valueOf(pct)
        );
    }
}
