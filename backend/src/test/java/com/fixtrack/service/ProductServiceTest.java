package com.fixtrack.service;

import com.fixtrack.dto.Dtos.ProductResponse;
import com.fixtrack.entity.Product;
import com.fixtrack.entity.Warranty;
import com.fixtrack.enumeration.ProductCategory;
import com.fixtrack.enumeration.WarrantyStatus;
import com.fixtrack.repository.ProductRepository;
import com.fixtrack.repository.UserRepository;
import com.fixtrack.repository.WarrantyRepository;
import com.fixtrack.service.impl.ProductServiceImpl;
import com.fixtrack.service.impl.WarrantyServiceImpl;
import com.fixtrack.util.ActivityLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;
    @Mock
    private UserRepository userRepository;
    @Mock
    private ReceiptService receiptService;
    @Mock
    private WarrantyRepository warrantyRepository;

    private WarrantyService warrantyService;
    private ProductService productService;

    @BeforeEach
    void setUp() {
        warrantyService = new WarrantyServiceImpl(warrantyRepository);
        productService = new ProductServiceImpl(
                productRepository, userRepository, receiptService, warrantyService, new ActivityLog());
    }

    private Product productWithWarranty(Long id, String name, ProductCategory category,
                                        LocalDate purchaseDate, BigDecimal price, int months) {
        Product p = new Product(name, category, "Brand", "Model", purchaseDate, price);
        p.setId(id);
        Warranty w = new Warranty(p, months, warrantyService.calculateExpiry(purchaseDate, months));
        p.setWarranty(w);
        return p;
    }

    @Test
    void activeWarranty24Months() {
        LocalDate today = LocalDate.of(2026, 6, 1);
        Product p = productWithWarranty(1L, "Laptop", ProductCategory.ELECTRONICS,
                LocalDate.of(2026, 1, 15), new BigDecimal("50000"), 24);

        ProductResponse res = productService.toResponse(p, today);

        assertEquals(LocalDate.of(2028, 1, 15), res.expiryDate());
        assertEquals(WarrantyStatus.ACTIVE, res.status());
        assertTrue(res.daysRemaining() > 30);
        assertTrue(res.remainingText().contains("year"));
    }

    @Test
    void expiringIn10Days() {
        LocalDate today = LocalDate.of(2026, 6, 1);
        LocalDate purchase = today.plusDays(10).minusMonths(1);
        Product p = productWithWarranty(2L, "Earbuds", ProductCategory.GADGETS,
                purchase, new BigDecimal("8000"), 1);

        ProductResponse res = productService.toResponse(p, today);

        assertEquals(today.plusDays(10), res.expiryDate());
        assertEquals(WarrantyStatus.EXPIRING_SOON, res.status());
        assertEquals(10, res.daysRemaining());
        assertEquals("10 days", res.remainingText());
    }

    @Test
    void expiredYesterday() {
        LocalDate today = LocalDate.of(2026, 6, 1);
        LocalDate purchase = today.minusDays(1).minusMonths(12);
        Product p = productWithWarranty(3L, "Toaster", ProductCategory.HOME_APPLIANCES,
                purchase, new BigDecimal("3000"), 12);

        ProductResponse res = productService.toResponse(p, today);

        assertEquals(today.minusDays(1), res.expiryDate());
        assertEquals(WarrantyStatus.EXPIRED, res.status());
        assertEquals(0, res.daysRemaining());
        assertEquals("Expired", res.remainingText());
    }

    @Test
    void zeroMonthsWarranty() {
        LocalDate today = LocalDate.of(2026, 6, 1);
        Product boughtToday = productWithWarranty(4L, "Cable", ProductCategory.GADGETS,
                today, new BigDecimal("500"), 0);
        Product boughtYesterday = productWithWarranty(5L, "Adapter", ProductCategory.GADGETS,
                today.minusDays(1), new BigDecimal("500"), 0);

        ProductResponse resToday = productService.toResponse(boughtToday, today);
        assertEquals(today, resToday.expiryDate());
        assertEquals(WarrantyStatus.EXPIRING_SOON, resToday.status());
        assertEquals(0, resToday.daysRemaining());
        assertEquals("Expires today", resToday.remainingText());

        ProductResponse resYesterday = productService.toResponse(boughtYesterday, today);
        assertEquals(today.minusDays(1), resYesterday.expiryDate());
        assertEquals(WarrantyStatus.EXPIRED, resYesterday.status());
        assertEquals(0, resYesterday.daysRemaining());
    }

    @Test
    void streamFilterByStatusCategoryAndSortByPrice() {
        LocalDate today = LocalDate.now();
        Product p1 = productWithWarranty(1L, "Phone", ProductCategory.ELECTRONICS,
                today.minusDays(5), new BigDecimal("25000"), 24);
        Product p2 = productWithWarranty(2L, "TV", ProductCategory.ELECTRONICS,
                today.minusDays(10), new BigDecimal("60000"), 24);
        Product p3 = productWithWarranty(3L, "Sofa", ProductCategory.FURNITURE,
                today.minusYears(2), new BigDecimal("40000"), 12);

        when(productRepository.findByOwnerEmailOrderByIdDesc("user@test.com"))
                .thenReturn(List.of(p1, p2, p3));

        List<ProductResponse> filtered = productService.list(
                "user@test.com", WarrantyStatus.ACTIVE, ProductCategory.ELECTRONICS, "price");

        assertEquals(2, filtered.size());
        assertEquals("TV", filtered.get(0).name());
        assertEquals("Phone", filtered.get(1).name());
    }
}
