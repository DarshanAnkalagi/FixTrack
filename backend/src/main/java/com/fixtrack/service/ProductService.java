package com.fixtrack.service;

import com.fixtrack.dto.Dtos.ProductRequest;
import com.fixtrack.dto.Dtos.ProductResponse;
import com.fixtrack.entity.Product;
import com.fixtrack.enumeration.ProductCategory;
import com.fixtrack.enumeration.WarrantyStatus;
import java.time.LocalDate;
import java.util.List;

public interface ProductService {
    List<ProductResponse> list(String email);
    List<ProductResponse> list(String email, WarrantyStatus status, ProductCategory category, String sort);
    ProductResponse get(String email, Long id);
    ProductResponse create(String email, ProductRequest request);
    ProductResponse update(String email, Long id, ProductRequest request);
    void delete(String email, Long id);
    Product findOwned(String email, Long id);
    ProductResponse toResponse(Product product, LocalDate today);
}
