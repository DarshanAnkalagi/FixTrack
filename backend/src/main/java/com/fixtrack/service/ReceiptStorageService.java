package com.fixtrack.service;

import java.io.InputStream;

/**
 * Abstraction over persistent binary storage for receipt documents.
 * Production uses private S3-compatible buckets (Neon Object Storage / Cloudflare R2 / S3);
 * local disk is reserved strictly for local development when STORAGE_MODE=local.
 */
public interface ReceiptStorageService {

    record StoredObject(String storageKey, String provider, String bucketName) {
    }

    StoredObject putObject(String objectKey, byte[] content, String contentType);

    InputStream getObject(String objectKey);

    void deleteObject(String objectKey);

    String getProviderName();

    String getBucketName();

    boolean isPersistentCloud();
}
