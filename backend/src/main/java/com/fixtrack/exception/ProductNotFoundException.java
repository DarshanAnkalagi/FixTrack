package com.fixtrack.exception;

import org.springframework.http.HttpStatus;

public class ProductNotFoundException extends FixTrackException {
    public ProductNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }

    public ProductNotFoundException(Long id) {
        this("Product not found with id: " + id);
    }
}
