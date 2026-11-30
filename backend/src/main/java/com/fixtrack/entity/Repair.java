package com.fixtrack.entity;

import com.fixtrack.enumeration.RepairStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Repair log entry associated with a Product.
 */
@Entity
@Table(name = "repairs")
public class Repair extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "repair_date", nullable = false)
    private LocalDate repairDate;

    @Column(length = 1000)
    private String description;

    @Column(name = "service_centre")
    private String serviceCentre;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal cost;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private RepairStatus status = RepairStatus.REPORTED;

    public Repair() {
        super();
    }

    public Repair(Product product, LocalDate repairDate, String description,
                  String serviceCentre, BigDecimal cost) {
        this(product, repairDate, description, serviceCentre, cost, RepairStatus.REPORTED);
    }

    public Repair(Product product, LocalDate repairDate, String description,
                  String serviceCentre, BigDecimal cost, RepairStatus status) {
        super();
        setProduct(product);
        setRepairDate(repairDate);
        setDescription(description);
        setServiceCentre(serviceCentre);
        setCost(cost);
        setStatus(status);
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public LocalDate getRepairDate() {
        return repairDate;
    }

    public void setRepairDate(LocalDate repairDate) {
        this.repairDate = repairDate;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description == null ? null : description.trim();
    }

    public String getServiceCentre() {
        return serviceCentre;
    }

    public void setServiceCentre(String serviceCentre) {
        this.serviceCentre = serviceCentre == null ? null : serviceCentre.trim();
    }

    public BigDecimal getCost() {
        return cost;
    }

    public void setCost(BigDecimal cost) {
        if (cost != null && cost.signum() < 0) {
            throw new IllegalArgumentException("Repair cost cannot be negative");
        }
        this.cost = cost;
    }

    public RepairStatus getStatus() {
        return status;
    }

    public void setStatus(RepairStatus status) {
        this.status = status == null ? RepairStatus.REPORTED : status;
    }

    @Override
    public String toString() {
        return "Repair{id=" + getId() + ", repairDate=" + repairDate + ", cost=" + cost + ", status=" + status + "}";
    }
}
