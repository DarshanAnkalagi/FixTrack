package com.fixtrack.exception;

import org.springframework.http.HttpStatus;

public class RepairNotFoundException extends FixTrackException {
    public RepairNotFoundException(String message) {
        super(HttpStatus.NOT_FOUND, message);
    }
}
