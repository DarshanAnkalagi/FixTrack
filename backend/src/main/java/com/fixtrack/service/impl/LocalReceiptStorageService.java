package com.fixtrack.service.impl;

import com.fixtrack.exception.FixTrackException;
import com.fixtrack.exception.ReceiptUploadException;
import com.fixtrack.service.ReceiptStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * Local filesystem fallback storage used ONLY during local development (STORAGE_MODE=local).
 * Never enabled in production (application-prod.properties forces STORAGE_MODE=s3).
 */
@Service
@ConditionalOnProperty(name = "app.storage.mode", havingValue = "local", matchIfMissing = true)
public class LocalReceiptStorageService implements ReceiptStorageService {

    private final Path root;

    public LocalReceiptStorageService(@Value("${app.upload.dir:uploads}") String dir) throws IOException {
        this.root = Paths.get(dir).toAbsolutePath().normalize();
        Files.createDirectories(this.root);
    }

    @Override
    public StoredObject putObject(String objectKey, byte[] content, String contentType) {
        Path target = resolveSafe(objectKey);
        try {
            if (target.getParent() != null) {
                Files.createDirectories(target.getParent());
            }
            Files.write(target, content);
            return new StoredObject(objectKey, "LOCAL", "local-disk");
        } catch (IOException ex) {
            throw new ReceiptUploadException("Failed to store receipt file", ex);
        }
    }

    @Override
    public InputStream getObject(String objectKey) {
        Path target = resolveSafe(objectKey);
        if (!Files.exists(target)) {
            throw new FixTrackException(HttpStatus.NOT_FOUND, "Document missing from storage");
        }
        try {
            return Files.newInputStream(target);
        } catch (IOException ex) {
            throw new ReceiptUploadException("Failed to read receipt file", ex);
        }
    }

    @Override
    public void deleteObject(String objectKey) {
        if (objectKey == null || objectKey.isBlank()) {
            return;
        }
        Path target = resolveSafe(objectKey);
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            throw new ReceiptUploadException("Failed to delete receipt file", ex);
        }
    }

    @Override
    public String getProviderName() {
        return "LOCAL";
    }

    @Override
    public String getBucketName() {
        return "local-disk";
    }

    @Override
    public boolean isPersistentCloud() {
        return false;
    }

    private Path resolveSafe(String objectKey) {
        Path target = root.resolve(objectKey).normalize();
        if (!target.startsWith(root)) {
            throw new ReceiptUploadException("Invalid storage path");
        }
        return target;
    }
}
