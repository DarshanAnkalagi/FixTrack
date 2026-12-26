package com.fixtrack.controller;

import com.fixtrack.dto.ApiResponse;
import com.fixtrack.dto.Dtos.ReceiptResponse;
import com.fixtrack.dto.Dtos.UserStorageUsageResponse;
import com.fixtrack.service.ReceiptService;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api")
public class ReceiptController {

    private final ReceiptService receiptService;

    public ReceiptController(ReceiptService receiptService) {
        this.receiptService = receiptService;
    }

    @GetMapping("/receipts/usage")
    public ApiResponse<UserStorageUsageResponse> usage(Authentication auth) {
        return ApiResponse.ok(receiptService.getUserStorageUsage(auth.getName()));
    }

    @GetMapping("/products/{pid}/receipts")
    public ApiResponse<List<ReceiptResponse>> list(Authentication auth, @PathVariable Long pid) {
        return ApiResponse.ok(receiptService.list(auth.getName(), pid));
    }

    @PostMapping(value = "/products/{pid}/receipts", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ReceiptResponse> upload(Authentication auth, @PathVariable Long pid,
                                               @RequestParam("file") MultipartFile file) {
        return ApiResponse.ok("Receipt uploaded", receiptService.upload(auth.getName(), pid, file));
    }

    @GetMapping("/receipts/{id}/download")
    public ResponseEntity<Resource> download(Authentication auth, @PathVariable Long id) {
        ReceiptService.FileData f = receiptService.download(auth.getName(), id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(f.contentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(f.name(), StandardCharsets.UTF_8).build().toString())
                .body(f.resource());
    }

    @DeleteMapping("/receipts/{id}")
    public ApiResponse<Void> delete(Authentication auth, @PathVariable Long id) {
        receiptService.delete(auth.getName(), id);
        return ApiResponse.ok("Receipt deleted", null);
    }
}
