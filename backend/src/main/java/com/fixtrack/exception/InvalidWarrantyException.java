package com.fixtrack.exception;

import org.springframework.http.HttpStatus;

public class InvalidWarrantyException extends FixTrackException {
    public InvalidWarrantyException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }
}
