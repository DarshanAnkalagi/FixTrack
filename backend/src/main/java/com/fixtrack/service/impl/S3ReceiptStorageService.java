package com.fixtrack.service.impl;

import com.fixtrack.exception.FixTrackException;
import com.fixtrack.exception.ReceiptUploadException;
import com.fixtrack.service.ReceiptStorageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3ClientBuilder;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import java.io.InputStream;
import java.net.URI;
import java.util.Objects;

/**
 * S3-compatible persistent cloud object storage implementation.
 * Supports Neon Object Storage (with path-style addressing + AWS_ENDPOINT_URL_S3),
 * Cloudflare R2, Backblaze B2, and standard AWS S3 private buckets.
 */
@Service
@ConditionalOnProperty(name = "app.storage.mode", havingValue = "s3")
public class S3ReceiptStorageService implements ReceiptStorageService {

    private static final Logger log = LoggerFactory.getLogger(S3ReceiptStorageService.class);

    private final S3Client s3;
    private final String bucket;
    private final String providerName;

    @Autowired
    public S3ReceiptStorageService(
            @Value("${app.storage.s3.provider-name:NEON_S3}") String providerName,
            @Value("${app.storage.s3.endpoint:}") String endpoint,
            @Value("${app.storage.s3.region:us-east-1}") String region,
            @Value("${app.storage.s3.bucket:}") String bucket,
            @Value("${app.storage.s3.access-key:}") String accessKey,
            @Value("${app.storage.s3.secret-key:}") String secretKey,
            @Value("${app.storage.s3.path-style:true}") boolean pathStyle) {

        if (isBlank(bucket) || isBlank(accessKey) || isBlank(secretKey)) {
            throw new IllegalStateException(
                    "S3 storage mode is enabled but STORAGE_BUCKET, STORAGE_ACCESS_KEY, or STORAGE_SECRET_KEY is missing.");
        }
        this.providerName = isBlank(providerName) ? "S3" : providerName.trim().toUpperCase();
        this.bucket = bucket.trim();

        S3ClientBuilder builder = S3Client.builder()
                .region(Region.of(isBlank(region) ? "us-east-1" : region.trim()))
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKey.trim(), secretKey.trim())))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(pathStyle)
                        .chunkedEncodingEnabled(false)
                        .build());

        if (!isBlank(endpoint)) {
            builder.endpointOverride(URI.create(endpoint.trim()));
        }

        this.s3 = builder.build();
        log.info("Initialized persistent cloud storage: provider={}, bucket={}, pathStyle={}",
                this.providerName, this.bucket, pathStyle);
    }

    /** Constructor used in unit tests with a mocked S3Client. */
    public S3ReceiptStorageService(S3Client s3, String bucket, String providerName) {
        this.s3 = Objects.requireNonNull(s3);
        this.bucket = Objects.requireNonNull(bucket);
        this.providerName = providerName;
    }

    @Override
    public StoredObject putObject(String objectKey, byte[] content, String contentType) {
        try {
            PutObjectRequest req = PutObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .contentType(contentType)
                    .contentLength((long) content.length)
                    .build();
            s3.putObject(req, RequestBody.fromBytes(content));
            return new StoredObject(objectKey, providerName, bucket);
        } catch (S3Exception ex) {
            log.error("Cloud storage upload failed for key {}: {}", objectKey, ex.getMessage());
            throw new ReceiptUploadException(HttpStatus.BAD_GATEWAY,
                    "Cloud document storage upload failed. Please try again.");
        } catch (RuntimeException ex) {
            log.error("Cloud storage communication error for key {}", objectKey, ex);
            throw new ReceiptUploadException(HttpStatus.BAD_GATEWAY,
                    "Cloud document storage is temporarily unreachable.");
        }
    }

    @Override
    public InputStream getObject(String objectKey) {
        try {
            GetObjectRequest req = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();
            return s3.getObject(req);
        } catch (NoSuchKeyException ex) {
            throw new FixTrackException(HttpStatus.NOT_FOUND, "Document not found in cloud storage");
        } catch (S3Exception ex) {
            if (ex.statusCode() == 404) {
                throw new FixTrackException(HttpStatus.NOT_FOUND, "Document not found in cloud storage");
            }
            log.error("Cloud storage download failed for key {}: {}", objectKey, ex.getMessage());
            throw new FixTrackException(HttpStatus.BAD_GATEWAY, "Failed to retrieve document from cloud storage");
        } catch (RuntimeException ex) {
            log.error("Cloud storage read error for key {}: {}", objectKey, ex.getMessage());
            throw new FixTrackException(HttpStatus.BAD_GATEWAY, "Cloud document storage is temporarily unreachable");
        }
    }

    @Override
    public void deleteObject(String objectKey) {
        if (isBlank(objectKey)) {
            return;
        }
        try {
            DeleteObjectRequest req = DeleteObjectRequest.builder()
                    .bucket(bucket)
                    .key(objectKey)
                    .build();
            s3.deleteObject(req);
        } catch (RuntimeException ex) {
            log.error("Cloud storage delete failed for key {}: {}", objectKey, ex.getMessage());
            throw new ReceiptUploadException(HttpStatus.BAD_GATEWAY,
                    "Failed to delete document from cloud storage");
        }
    }

    @Override
    public String getProviderName() {
        return providerName;
    }

    @Override
    public String getBucketName() {
        return bucket;
    }

    @Override
    public boolean isPersistentCloud() {
        return true;
    }

    private static boolean isBlank(String val) {
        return val == null || val.isBlank();
    }
}
