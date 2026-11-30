package com.fixtrack.exception;

import com.fixtrack.dto.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void customExceptionsMapToExpectedHttpStatusCodes() {
        ResponseEntity<ApiResponse<Void>> pNotFound =
                handler.handleFixTrack(new ProductNotFoundException(99L));
        assertEquals(HttpStatus.NOT_FOUND, pNotFound.getStatusCode());
        assertFalse(pNotFound.getBody().isSuccess());

        ResponseEntity<ApiResponse<Void>> wNotFound =
                handler.handleFixTrack(new WarrantyNotFoundException("Warranty missing"));
        assertEquals(HttpStatus.NOT_FOUND, wNotFound.getStatusCode());

        ResponseEntity<ApiResponse<Void>> rNotFound =
                handler.handleFixTrack(new RepairNotFoundException("Repair missing"));
        assertEquals(HttpStatus.NOT_FOUND, rNotFound.getStatusCode());

        ResponseEntity<ApiResponse<Void>> badWarranty =
                handler.handleFixTrack(new InvalidWarrantyException("Invalid months"));
        assertEquals(HttpStatus.BAD_REQUEST, badWarranty.getStatusCode());

        ResponseEntity<ApiResponse<Void>> badUpload =
                handler.handleFixTrack(new ReceiptUploadException("Bad file type"));
        assertEquals(HttpStatus.BAD_REQUEST, badUpload.getStatusCode());

        ResponseEntity<ApiResponse<Void>> tooBig =
                handler.handleTooBig(new MaxUploadSizeExceededException(10_485_760L));
        assertEquals(HttpStatus.PAYLOAD_TOO_LARGE, tooBig.getStatusCode());
        assertFalse(tooBig.getBody().isSuccess());
    }
}
