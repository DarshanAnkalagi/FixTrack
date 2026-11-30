package com.fixtrack.exception;

import org.springframework.http.HttpStatus;

/**
 * Base custom runtime exception for FixTrack domain errors.
 */
public class FixTrackException extends RuntimeException {
    private final HttpStatus status;

    public FixTrackException(HttpStatus status, String message) {
        super(message);
        this.status = status;
    }

    public FixTrackException(HttpStatus status, String message, Throwable cause) {
        super(message, cause);
        this.status = status;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
