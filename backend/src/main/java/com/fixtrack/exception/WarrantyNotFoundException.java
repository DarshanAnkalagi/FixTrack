package com.fixtrack.exception;

import org.springframework.http.HttpStatus;

public class WarrantyNotFoundException extends FixTrackException {
    public WarrantyNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
