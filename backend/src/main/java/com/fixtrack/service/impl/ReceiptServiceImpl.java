package com.fixtrack.service.impl;

import com.fixtrack.dto.Dtos.ReceiptResponse;
import com.fixtrack.dto.Dtos.UserStorageUsageResponse;
import com.fixtrack.entity.Product;
import com.fixtrack.entity.Receipt;
import com.fixtrack.exception.FixTrackException;
import com.fixtrack.exception.ProductNotFoundException;
import com.fixtrack.exception.ReceiptUploadException;
import com.fixtrack.repository.ProductRepository;
import com.fixtrack.repository.ReceiptRepository;
import com.fixtrack.service.ReceiptService;
import com.fixtrack.service.ReceiptStorageService;
import com.fixtrack.service.ReceiptStorageService.StoredObject;
import com.fixtrack.util.ActivityLog;
import com.fixtrack.util.ReceiptFileValidator;
import com.fixtrack.util.ReceiptFileValidator.ValidatedFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.InputStream;
import java.util.List;
import java.util.UUID;

@Service
public class ReceiptServiceImpl implements ReceiptService {

    private static final Logger log = LoggerFactory.getLogger(ReceiptServiceImpl.class);

    private final ReceiptRepository receipts;
    private final ProductRepository products;
    private final ReceiptStorageService storage;
    private final ActivityLog activityLog;
    private final long maxFileBytes;
    private final long maxDocsPerUser;
    private final long maxBytesPerUser;
    private final long maxTotalStorageBytes;

    public ReceiptServiceImpl(ReceiptRepository receipts,
                              ProductRepository products,
                              ReceiptStorageService storage,
                              ActivityLog activityLog,
                              long maxFileBytes) {
        this(receipts, products, storage, activityLog, maxFileBytes, 20L, 41943040L, 2147483648L);
    }

    @Autowired
    public ReceiptServiceImpl(ReceiptRepository receipts,
                              ProductRepository products,
                              ReceiptStorageService storage,
                              ActivityLog activityLog,
                              @Value("${app.limits.max-file-bytes:2097152}") long maxFileBytes,
                              @Value("${app.limits.max-docs-per-user:20}") long maxDocsPerUser,
                              @Value("${app.limits.max-bytes-per-user:41943040}") long maxBytesPerUser,
                              @Value("${app.limits.max-total-storage-bytes:2147483648}") long maxTotalStorageBytes) {
        this.receipts = receipts;
        this.products = products;
        this.storage = storage;
        this.activityLog = activityLog;
        this.maxFileBytes = maxFileBytes;
        this.maxDocsPerUser = maxDocsPerUser;
        this.maxBytesPerUser = maxBytesPerUser;
        this.maxTotalStorageBytes = maxTotalStorageBytes;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ReceiptResponse> list(String email, Long productId) {
        Product product = findOwnedProduct(email, productId);
        return receipts.findByProductIdOrderByUploadedAtDesc(product.getId()).stream()
                .map(this::map)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public UserStorageUsageResponse getUserStorageUsage(String email) {
        long docCount = receipts.countByProductOwnerEmail(email);
        long usedBytes = receipts.sumSizeByOwnerEmail(email);
        return new UserStorageUsageResponse(docCount, maxDocsPerUser, usedBytes, maxBytesPerUser, maxFileBytes);
    }

    @Override
    @Transactional
    public ReceiptResponse upload(String email, Long productId, MultipartFile file) {
        Product product = findOwnedProduct(email, productId);
        ValidatedFile validated = ReceiptFileValidator.validateAndRead(file, maxFileBytes);

        enforceQuotas(email, validated.bytes().length);

        String storedFileName = UUID.randomUUID() + validated.extension();
        Long ownerId = product.getOwner().getId();
        String objectKey = "users/" + ownerId + "/products/" + product.getId() + "/" + storedFileName;

        StoredObject storedObject = storage.putObject(objectKey, validated.bytes(), validated.mimeType());
        boolean savedInDb = false;
        try {
            Receipt receipt = new Receipt(
                    product,
                    validated.originalName(),
                    storedFileName,
                    storedObject.storageKey(),
                    storedObject.provider(),
                    storedObject.bucketName(),
                    validated.mimeType(),
                    (long) validated.bytes().length
            );
            Receipt saved = receipts.save(receipt);
            savedInDb = true;
            activityLog.record(email, "Uploaded receipt " + validated.originalName() + " for " + product.getName());
            return map(saved);
        } finally {
            if (!savedInDb) {
                try {
                    storage.deleteObject(storedObject.storageKey());
                } catch (RuntimeException cleanupEx) {
                    log.warn("Failed to rollback orphaned object {}: {}",
                            storedObject.storageKey(), cleanupEx.getMessage());
                }
            }
        }
    }

    private void enforceQuotas(String email, long incomingBytes) {
        long userDocs = receipts.countByProductOwnerEmail(email);
        if (maxDocsPerUser > 0 && userDocs >= maxDocsPerUser) {
            throw new ReceiptUploadException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "Document limit reached: maximum " + maxDocsPerUser
                            + " documents per account. Delete an existing receipt to upload a new one.");
        }

        long userUsedBytes = receipts.sumSizeByOwnerEmail(email);
        if (maxBytesPerUser > 0 && userUsedBytes + incomingBytes > maxBytesPerUser) {
            throw new ReceiptUploadException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "Account storage quota reached (max " + ReceiptFileValidator.formatLimitMb(maxBytesPerUser)
                            + "). Delete an existing receipt to free space.");
        }

        long globalUsedBytes = receipts.sumTotalSize();
        if (maxTotalStorageBytes > 0 && globalUsedBytes + incomingBytes > maxTotalStorageBytes) {
            throw new ReceiptUploadException(HttpStatus.INSUFFICIENT_STORAGE,
                    "System storage capacity target (" + ReceiptFileValidator.formatLimitMb(maxTotalStorageBytes)
                            + ") reached. Existing documents are safe; please contact the administrator.");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public FileData download(String email, Long receiptId) {
        Receipt receipt = receipts.findByIdAndProductOwnerEmail(receiptId, email)
                .orElseThrow(() -> new FixTrackException(HttpStatus.NOT_FOUND, "Receipt not found"));
        String key = resolveStorageKey(receipt);
        InputStream stream = storage.getObject(key);
        return new FileData(new InputStreamResource(stream), receipt.getOriginalName(), receipt.getContentType());
    }

    @Override
    @Transactional
    public void delete(String email, Long receiptId) {
        Receipt receipt = receipts.findByIdAndProductOwnerEmail(receiptId, email)
                .orElseThrow(() -> new FixTrackException(HttpStatus.NOT_FOUND, "Receipt not found"));
        String key = resolveStorageKey(receipt);
        storage.deleteObject(key);
        receipt.getProduct().getReceipts().remove(receipt);
        activityLog.record(email, "Deleted receipt " + receipt.getOriginalName());
    }

    @Override
    public void deleteFiles(Product product) {
        for (Receipt r : product.getReceipts()) {
            try {
                storage.deleteObject(resolveStorageKey(r));
            } catch (RuntimeException ex) {
                log.warn("Failed to remove stored receipt {} during product delete: {}",
                        r.getId(), ex.getMessage());
            }
        }
    }

    private String resolveStorageKey(Receipt r) {
        return (r.getStorageKey() != null && !r.getStorageKey().isBlank())
                ? r.getStorageKey()
                : r.getStoredName();
    }

    private Product findOwnedProduct(String email, Long id) {
        return products.findByIdAndOwnerEmail(id, email)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    private ReceiptResponse map(Receipt r) {
        return new ReceiptResponse(r.getId(), r.getOriginalName(), r.getContentType(), r.getSize(), r.getUploadedAt());
    }
}
