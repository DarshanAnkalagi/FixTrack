package com.fixtrack.util;

import com.fixtrack.exception.ReceiptUploadException;
import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Set;

/**
 * Shared receipt validation helpers (size, MIME type, magic-byte signature, and safe filename).
 */
public final class ReceiptFileValidator {

    public static final Set<String> ALLOWED_TYPES = Set.of("application/pdf", "image/png", "image/jpeg");

    private ReceiptFileValidator() {
    }

    public static ValidatedFile validateAndRead(MultipartFile file, long maxBytes) {
        if (file == null || file.isEmpty()) {
            throw new ReceiptUploadException("File is empty");
        }
        if (file.getSize() > maxBytes) {
            throw new ReceiptUploadException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "File too large (max " + formatLimitMb(maxBytes) + ")");
        }
        String rawType = file.getContentType();
        String mimeType = rawType == null ? null : rawType.toLowerCase(Locale.ROOT).split(";")[0].trim();
        if (mimeType == null || !ALLOWED_TYPES.contains(mimeType)) {
            throw new ReceiptUploadException("Only PDF, PNG and JPG files are allowed");
        }

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new ReceiptUploadException("Unable to read uploaded file", ex);
        }

        if (bytes.length == 0) {
            throw new ReceiptUploadException("File is empty");
        }
        if (bytes.length > maxBytes) {
            throw new ReceiptUploadException(HttpStatus.PAYLOAD_TOO_LARGE,
                    "File too large (max " + formatLimitMb(maxBytes) + ")");
        }
        if (!matchesMagicBytes(bytes, mimeType)) {
            throw new ReceiptUploadException("File contents do not match the declared PDF/PNG/JPG format");
        }

        String original = sanitizeOriginalName(file.getOriginalFilename());
        String ext = safeExtension(original, mimeType);
        return new ValidatedFile(original, ext, mimeType, bytes);
    }

    public static String formatLimitMb(long maxBytes) {
        long mb = maxBytes / (1024L * 1024L);
        if (mb >= 1 && maxBytes % (1024L * 1024L) == 0) {
            return mb + " MB";
        }
        long kb = Math.max(1L, maxBytes / 1024L);
        return kb + " KB";
    }

    private static boolean matchesMagicBytes(byte[] bytes, String mimeType) {
        return switch (mimeType) {
            case "application/pdf" -> bytes.length >= 4
                    && bytes[0] == '%' && bytes[1] == 'P' && bytes[2] == 'D' && bytes[3] == 'F';
            case "image/png" -> bytes.length >= 8
                    && (bytes[0] & 0xFF) == 0x89 && bytes[1] == 'P' && bytes[2] == 'N' && bytes[3] == 'G'
                    && bytes[4] == 0x0D && bytes[5] == 0x0A && bytes[6] == 0x1A && bytes[7] == 0x0A;
            case "image/jpeg" -> bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8 && (bytes[2] & 0xFF) == 0xFF;
            default -> false;
        };
    }

    private static String sanitizeOriginalName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "receipt";
        }
        String name = Paths.get(raw).getFileName().toString().trim();
        if (name.isBlank() || ".".equals(name) || "..".equals(name)) {
            return "receipt";
        }
        return name.length() > 200 ? name.substring(name.length() - 200) : name;
    }

    private static String safeExtension(String original, String mimeType) {
        String ext = original.contains(".") ? original.substring(original.lastIndexOf('.')).toLowerCase(Locale.ROOT) : "";
        if (ext.matches("\\.(pdf|png|jpg|jpeg)")) {
            return ext;
        }
        return switch (mimeType) {
            case "application/pdf" -> ".pdf";
            case "image/png" -> ".png";
            default -> ".jpg";
        };
    }

    public record ValidatedFile(String originalName, String extension, String mimeType, byte[] bytes) {
    }
}
