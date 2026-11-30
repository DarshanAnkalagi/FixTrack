package com.fixtrack.service;

import com.fixtrack.entity.Product;
import com.fixtrack.entity.Warranty;
import com.fixtrack.enumeration.WarrantyStatus;
import java.time.LocalDate;

public interface WarrantyService {
    int EXPIRING_SOON_DAYS = 30;

    LocalDate calculateExpiry(LocalDate purchaseDate, int warrantyMonths);
    LocalDate calculateExpiry(Product product);
    WarrantyStatus computeStatus(LocalDate expiryDate, LocalDate today);
    Warranty getByProductId(String email, Long productId);
}
