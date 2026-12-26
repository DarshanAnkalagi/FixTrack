package com.fixtrack.controller;

import com.fixtrack.dto.ApiResponse;
import com.fixtrack.dto.Dtos.ExtractedProductResponse;
import com.fixtrack.dto.Dtos.ProductRequest;
import com.fixtrack.dto.Dtos.ProductResponse;
import com.fixtrack.enumeration.ProductCategory;
import com.fixtrack.enumeration.WarrantyStatus;
import com.fixtrack.service.ProductService;
import com.fixtrack.service.ReceiptExtractionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;
    private final ReceiptExtractionService extractionService;

    public ProductController(ProductService productService, ReceiptExtractionService extractionService) {
        this.productService = productService;
        this.extractionService = extractionService;
    }

    @GetMapping
    public ApiResponse<List<ProductResponse>> list(
            Authentication auth,
            @RequestParam(required = false) WarrantyStatus status,
            @RequestParam(required = false) ProductCategory category,
            @RequestParam(required = false, defaultValue = "newest") String sort) {
        return ApiResponse.ok(productService.list(auth.getName(), status, category, sort));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProductResponse> get(Authentication auth, @PathVariable Long id) {
        return ApiResponse.ok(productService.get(auth.getName(), id));
    }

    @PostMapping(value = "/extract-receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<ExtractedProductResponse> extractReceipt(@RequestParam("file") MultipartFile file) {
        return ApiResponse.ok("Receipt analyzed", extractionService.extract(file));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProductResponse> create(Authentication auth, @Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok("Product created", productService.create(auth.getName(), request));
    }

    @PutMapping("/{id}")
    public ApiResponse<ProductResponse> update(Authentication auth, @PathVariable Long id,
                                               @Valid @RequestBody ProductRequest request) {
        return ApiResponse.ok("Product updated", productService.update(auth.getName(), id, request));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(Authentication auth, @PathVariable Long id) {
        productService.delete(auth.getName(), id);
        return ApiResponse.ok("Product deleted", null);
    }
}
