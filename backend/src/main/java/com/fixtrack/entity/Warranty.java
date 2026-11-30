package com.fixtrack.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

/**
 * Warranty details belonging 1:1 to a Product.
 */
@Entity
@Table(name = "warranties")
public class Warranty extends BaseEntity {

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", unique = true, nullable = false)
    private Product product;

    @Column(name = "duration_months", nullable = false)
    private Integer durationMonths;

    @Column(name = "expiry_date", nullable = false)
    private LocalDate expiryDate;

    public Warranty() {
        super();
    }

    public Warranty(Product product, Integer durationMonths, LocalDate expiryDate) {
        this();
        setProduct(product);
        setDurationMonths(durationMonths);
        setExpiryDate(expiryDate);
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public Integer getDurationMonths() {
        return durationMonths;
    }

    public void setDurationMonths(Integer durationMonths) {
        if (durationMonths == null || durationMonths < 0) {
            throw new IllegalArgumentException("Warranty duration months must be 0 or greater");
        }
        this.durationMonths = durationMonths;
    }

    public LocalDate getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(LocalDate expiryDate) {
        this.expiryDate = expiryDate;
    }

    @Override
    public String toString() {
        return "Warranty{id=" + getId() + ", durationMonths=" + durationMonths + ", expiryDate=" + expiryDate + "}";
    }
}
