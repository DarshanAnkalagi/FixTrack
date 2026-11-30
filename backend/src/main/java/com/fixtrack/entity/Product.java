package com.fixtrack.entity;

import com.fixtrack.enumeration.ProductCategory;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Purchased product tracked by a user.
 * Implements Comparable to define natural ordering by purchase date.
 */
@Entity
@Table(name = "products")
public class Product extends BaseEntity implements Comparable<Product> {

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ProductCategory category = ProductCategory.OTHER;

    private String brand;
    private String model;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    @Column(name = "purchase_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal purchasePrice;

    @Column(name = "reminder_enabled", nullable = false)
    private Boolean reminderEnabled = Boolean.TRUE;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User owner;

    @OneToOne(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private Warranty warranty;

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Repair> repairs = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Receipt> receipts = new ArrayList<>();

    public Product() {
        super();
    }

    public Product(String name, ProductCategory category, String brand, String model,
                   LocalDate purchaseDate, BigDecimal purchasePrice) {
        this(name, category, brand, model, purchaseDate, purchasePrice, Boolean.TRUE);
    }

    public Product(String name, ProductCategory category, String brand, String model,
                   LocalDate purchaseDate, BigDecimal purchasePrice, Boolean reminderEnabled) {
        super();
        setName(name);
        setCategory(category);
        setBrand(brand);
        setModel(model);
        setPurchaseDate(purchaseDate);
        setPurchasePrice(purchasePrice);
        setReminderEnabled(reminderEnabled);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Product name cannot be blank");
        }
        this.name = name.trim();
    }

    public ProductCategory getCategory() {
        return category;
    }

    public void setCategory(ProductCategory category) {
        this.category = category == null ? ProductCategory.OTHER : category;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand == null ? null : brand.trim();
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model == null ? null : model.trim();
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public void setPurchaseDate(LocalDate purchaseDate) {
        this.purchaseDate = purchaseDate;
    }

    public BigDecimal getPurchasePrice() {
        return purchasePrice;
    }

    public void setPurchasePrice(BigDecimal purchasePrice) {
        if (purchasePrice != null && purchasePrice.signum() < 0) {
            throw new IllegalArgumentException("Purchase price cannot be negative");
        }
        this.purchasePrice = purchasePrice;
    }

    public Boolean getReminderEnabled() {
        return reminderEnabled;
    }

    public void setReminderEnabled(Boolean reminderEnabled) {
        this.reminderEnabled = reminderEnabled == null ? Boolean.TRUE : reminderEnabled;
    }

    public User getOwner() {
        return owner;
    }

    public void setOwner(User owner) {
        this.owner = owner;
    }

    public Warranty getWarranty() {
        return warranty;
    }

    public void setWarranty(Warranty warranty) {
        this.warranty = warranty;
    }

    public List<Repair> getRepairs() {
        return repairs;
    }

    public void setRepairs(List<Repair> repairs) {
        this.repairs = repairs == null ? new ArrayList<>() : repairs;
    }

    public List<Receipt> getReceipts() {
        return receipts;
    }

    public void setReceipts(List<Receipt> receipts) {
        this.receipts = receipts == null ? new ArrayList<>() : receipts;
    }

    @Override
    public int compareTo(Product other) {
        return Comparator.comparing(Product::getPurchaseDate, Comparator.nullsLast(Comparator.naturalOrder()))
                .thenComparing(Product::getId, Comparator.nullsLast(Comparator.naturalOrder()))
                .compare(this, other);
    }

    @Override
    public String toString() {
        return "Product{id=" + getId() + ", name='" + name + "', category=" + category
                + ", purchaseDate=" + purchaseDate + ", purchasePrice=" + purchasePrice + "}";
    }
}
