package com.fixtrack.service;

import com.fixtrack.dto.Dtos.ExtractedProductResponse;
import org.springframework.web.multipart.MultipartFile;

public interface ReceiptExtractionService {
    ExtractedProductResponse extract(MultipartFile file);
}
