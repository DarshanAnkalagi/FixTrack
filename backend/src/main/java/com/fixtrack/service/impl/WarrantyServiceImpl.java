package com.fixtrack.service.impl;

import com.fixtrack.entity.Product;
import com.fixtrack.entity.Warranty;
import com.fixtrack.enumeration.WarrantyStatus;
import com.fixtrack.exception.InvalidWarrantyException;
import com.fixtrack.exception.WarrantyNotFoundException;
import com.fixtrack.repository.WarrantyRepository;
import com.fixtrack.service.WarrantyService;
import com.fixtrack.util.DateUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;

@Service
public class WarrantyServiceImpl implements WarrantyService {

    private final WarrantyRepository warranties;

    public WarrantyServiceImpl(WarrantyRepository warranties) {
        this.warranties = warranties;
    }

    /**
     * Calculates warranty expiry date from a purchase date and duration in months.
     */
    @Override
    public LocalDate calculateExpiry(LocalDate purchaseDate, int warrantyMonths) {
        if (purchaseDate == null) {
            throw new InvalidWarrantyException("Purchase date is required");
        }
        if (warrantyMonths < 0) {
            throw new InvalidWarrantyException("Warranty months must be 0 or greater");
        }
        return purchaseDate.plusMonths(warrantyMonths);
    }

    /**
     * Overloaded helper computing expiry directly from a Product and its attached Warranty.
     */
    @Override
    public LocalDate calculateExpiry(Product product) {
        if (product == null || product.getWarranty() == null) {
            throw new WarrantyNotFoundException("Warranty details missing for product");
        }
        return calculateExpiry(product.getPurchaseDate(), product.getWarranty().getDurationMonths());
    }

    @Override
    public WarrantyStatus computeStatus(LocalDate expiryDate, LocalDate today) {
        if (expiryDate == null) {
            throw new InvalidWarrantyException("Expiry date is required");
        }
        long days = DateUtil.daysBetween(today, expiryDate);
        if (days < 0) {
            return WarrantyStatus.EXPIRED;
        }
        if (days <= EXPIRING_SOON_DAYS) {
            return WarrantyStatus.EXPIRING_SOON;
        }
        return WarrantyStatus.ACTIVE;
    }

    @Override
    @Transactional(readOnly = true)
    public Warranty getByProductId(String email, Long productId) {
        return warranties.findByProductIdAndProductOwnerEmail(productId, email)
                .orElseThrow(() -> new WarrantyNotFoundException("Warranty not found for product " + productId));
    }
}
