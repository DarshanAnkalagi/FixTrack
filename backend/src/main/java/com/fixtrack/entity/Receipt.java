package com.fixtrack.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Uploaded receipt file metadata linked to a Product. Binary contents live on disk.
 */
@Entity
@Table(name = "receipts")
public class Receipt extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "original_name", nullable = false)
    private String originalName;

    @Column(name = "stored_name", nullable = false)
    private String storedName;

    @Column(name = "storage_key", length = 512)
    private String storageKey;

    @Column(name = "storage_provider", length = 32)
    private String storageProvider;

    @Column(name = "bucket_name", length = 128)
    private String bucketName;

    @Column(name = "content_type")
    private String contentType;

    @Column(nullable = false)
    private Long size;

    @Column(name = "uploaded_at", nullable = false)
    private LocalDateTime uploadedAt = LocalDateTime.now();

    public Receipt() {
        super();
    }

    public Receipt(Product product, String originalName, String storedName, String contentType, Long size) {
        this(product, originalName, storedName, storedName, "LOCAL", null, contentType, size);
    }

    public Receipt(Product product, String originalName, String storedName, String storageKey,
                   String storageProvider, String bucketName, String contentType, Long size) {
        super();
        setProduct(product);
        setOriginalName(originalName);
        setStoredName(storedName);
        setStorageKey(storageKey);
        setStorageProvider(storageProvider);
        setBucketName(bucketName);
        setContentType(contentType);
        setSize(size);
        this.uploadedAt = LocalDateTime.now();
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public String getOriginalName() {
        return originalName;
    }

    public void setOriginalName(String originalName) {
        this.originalName = originalName;
    }

    public String getStoredName() {
        return storedName;
    }

    public void setStoredName(String storedName) {
        this.storedName = storedName;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public void setStorageKey(String storageKey) {
        this.storageKey = storageKey;
    }

    public String getStorageProvider() {
        return storageProvider;
    }

    public void setStorageProvider(String storageProvider) {
        this.storageProvider = storageProvider;
    }

    public String getBucketName() {
        return bucketName;
    }

    public void setBucketName(String bucketName) {
        this.bucketName = bucketName;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public Long getSize() {
        return size;
    }

    public void setSize(Long size) {
        if (size != null && size < 0) {
            throw new IllegalArgumentException("File size cannot be negative");
        }
        this.size = size;
    }

    public LocalDateTime getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(LocalDateTime uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    @Override
    public String toString() {
        return "Receipt{id=" + getId() + ", originalName='" + originalName + "', size=" + size + "}";
    }
}
