package com.fixtrack.service;

import com.fixtrack.dto.Dtos.ReceiptResponse;
import com.fixtrack.dto.Dtos.UserStorageUsageResponse;
import com.fixtrack.entity.Product;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

public interface ReceiptService {
    record FileData(Resource resource, String name, String contentType) {}

    List<ReceiptResponse> list(String email, Long productId);
    ReceiptResponse upload(String email, Long productId, MultipartFile file);
    FileData download(String email, Long receiptId);
    void delete(String email, Long receiptId);
    void deleteFiles(Product product);
    UserStorageUsageResponse getUserStorageUsage(String email);
}
