package com.fixtrack.exception;

import org.springframework.http.HttpStatus;

public class ReceiptUploadException extends FixTrackException {
    public ReceiptUploadException(String message) {
        super(HttpStatus.BAD_REQUEST, message);
    }

    public ReceiptUploadException(HttpStatus status, String message) {
        super(status, message);
    }

    public ReceiptUploadException(String message, Throwable cause) {
        super(HttpStatus.INTERNAL_SERVER_ERROR, message, cause);
    }
}
