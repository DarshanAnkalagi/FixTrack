package com.fixtrack.service.impl;

import com.fixtrack.dto.Dtos.ReceiptResponse;
import com.fixtrack.entity.Product;
import com.fixtrack.entity.Receipt;
import com.fixtrack.exception.FixTrackException;
import com.fixtrack.exception.ProductNotFoundException;
import com.fixtrack.exception.ReceiptUploadException;
import com.fixtrack.repository.ProductRepository;
import com.fixtrack.repository.ReceiptRepository;
import com.fixtrack.service.ReceiptService;
import com.fixtrack.util.ActivityLog;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.UrlResource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class ReceiptServiceImpl implements ReceiptService {

    private static final Set<String> ALLOWED_TYPES = Set.of("application/pdf", "image/png", "image/jpeg");
    private static final long MAX_BYTES = 10L * 1024L * 1024L;

    private final ReceiptRepository receipts;
    private final ProductRepository products;
    private final Path root;
    private final ActivityLog activityLog;

    public ReceiptServiceImpl(ReceiptRepository receipts,
                              ProductRepository products,
                              @Value("${app.upload.dir}") String dir,
                              ActivityLog activityLog) throws IOException {
        this.receipts = receipts;
        this.products = products;
        this.root = Paths.get(dir).toAbsolutePath().normalize();
        this.activityLog = activityLog;
        Files.createDirectories(this.root);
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
    @Transactional
    public ReceiptResponse upload(String email, Long productId, MultipartFile file) {
        Product product = findOwnedProduct(email, productId);
        if (file == null || file.isEmpty()) {
            throw new ReceiptUploadException("File is empty");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ReceiptUploadException(HttpStatus.PAYLOAD_TOO_LARGE, "File too large (max 10 MB)");
        }
        String rawType = file.getContentType();
        String type = rawType == null ? null : rawType.toLowerCase(Locale.ROOT).split(";")[0].trim();
        if (type == null || !ALLOWED_TYPES.contains(type)) {
            throw new ReceiptUploadException("Only PDF, PNG and JPG files are allowed");
        }

        String original = (file.getOriginalFilename() == null || file.getOriginalFilename().isBlank())
                ? "receipt"
                : Paths.get(file.getOriginalFilename()).getFileName().toString();
        if (original.isBlank() || ".".equals(original) || "..".equals(original)) {
            original = "receipt";
        }
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')) : "";
        if (!ext.matches("\\.[a-zA-Z0-9]{1,10}")) {
            ext = "";
        }
        String stored = UUID.randomUUID() + ext;
        Path target = root.resolve(stored).normalize();
        if (!target.startsWith(root)) {
            throw new ReceiptUploadException("Invalid storage path");
        }

        boolean savedInDb = false;
        try (InputStream in = file.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            Receipt receipt = new Receipt(product, original, stored, type, file.getSize());
            Receipt saved = receipts.save(receipt);
            savedInDb = true;
            activityLog.record(email, "Uploaded receipt " + original + " for " + product.getName());
            return map(saved);
        } catch (IOException ex) {
            throw new ReceiptUploadException("Failed to store receipt file", ex);
        } finally {
            if (!savedInDb) {
                try {
                    Files.deleteIfExists(target);
                } catch (IOException ignored) {
                    // Best-effort cleanup if DB insert failed after file copy
                }
            }
        }
    }

    @Override
    @Transactional(readOnly = true)
    public FileData download(String email, Long receiptId) {
        Receipt receipt = receipts.findByIdAndProductOwnerEmail(receiptId, email)
                .orElseThrow(() -> new FixTrackException(HttpStatus.NOT_FOUND, "Receipt not found"));
        Path path = root.resolve(receipt.getStoredName()).normalize();
        if (!path.startsWith(root) || !Files.exists(path)) {
            throw new FixTrackException(HttpStatus.NOT_FOUND, "File missing on server");
        }
        try {
            return new FileData(new UrlResource(path.toUri()), receipt.getOriginalName(), receipt.getContentType());
        } catch (MalformedURLException ex) {
            throw new ReceiptUploadException("Invalid receipt URI", ex);
        }
    }

    @Override
    @Transactional
    public void delete(String email, Long receiptId) {
        Receipt receipt = receipts.findByIdAndProductOwnerEmail(receiptId, email)
                .orElseThrow(() -> new FixTrackException(HttpStatus.NOT_FOUND, "Receipt not found"));
        Path target = root.resolve(receipt.getStoredName()).normalize();
        try {
            if (target.startsWith(root)) {
                Files.deleteIfExists(target);
            }
        } catch (IOException ex) {
            throw new ReceiptUploadException("Failed to delete receipt file from disk", ex);
        } finally {
            receipt.getProduct().getReceipts().remove(receipt);
        }
        activityLog.record(email, "Deleted receipt " + receipt.getOriginalName());
    }

    @Override
    public void deleteFiles(Product product) {
        for (Receipt r : product.getReceipts()) {
            try {
                Path target = root.resolve(r.getStoredName()).normalize();
                if (target.startsWith(root)) {
                    Files.deleteIfExists(target);
                }
            } catch (IOException ignored) {
                // Best-effort cleanup during cascade product deletion
            }
        }
    }

    private Product findOwnedProduct(String email, Long id) {
        return products.findByIdAndOwnerEmail(id, email)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    private ReceiptResponse map(Receipt r) {
        return new ReceiptResponse(r.getId(), r.getOriginalName(), r.getContentType(), r.getSize(), r.getUploadedAt());
    }
}
