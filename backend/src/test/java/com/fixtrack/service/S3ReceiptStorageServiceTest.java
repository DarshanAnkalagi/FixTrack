package com.fixtrack.service;

import com.fixtrack.exception.FixTrackException;
import com.fixtrack.exception.ReceiptUploadException;
import com.fixtrack.service.ReceiptStorageService.StoredObject;
import com.fixtrack.service.impl.S3ReceiptStorageService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.AbortableInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class S3ReceiptStorageServiceTest {

    @Test
    void putsGetsAndDeletesObjectsInConfiguredBucket() throws Exception {
        S3Client s3 = mock(S3Client.class);
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenReturn(PutObjectResponse.builder().build());
        when(s3.getObject(any(GetObjectRequest.class)))
                .thenReturn(new ResponseInputStream<>(
                        GetObjectResponse.builder().build(),
                        AbortableInputStream.create(new ByteArrayInputStream("pdf-data".getBytes(StandardCharsets.UTF_8)))));

        S3ReceiptStorageService storage = new S3ReceiptStorageService(s3, "fixtrack-private", "NEON_S3");
        byte[] content = "%PDF-1.4 sample".getBytes(StandardCharsets.UTF_8);

        StoredObject stored = storage.putObject("users/1/products/2/abc.pdf", content, "application/pdf");
        assertEquals("users/1/products/2/abc.pdf", stored.storageKey());
        assertEquals("NEON_S3", stored.provider());
        assertEquals("fixtrack-private", stored.bucketName());
        assertTrue(storage.isPersistentCloud());

        ArgumentCaptor<PutObjectRequest> putCap = ArgumentCaptor.forClass(PutObjectRequest.class);
        verify(s3).putObject(putCap.capture(), any(RequestBody.class));
        assertEquals("fixtrack-private", putCap.getValue().bucket());
        assertEquals("users/1/products/2/abc.pdf", putCap.getValue().key());
        assertEquals("application/pdf", putCap.getValue().contentType());

        try (var in = storage.getObject("users/1/products/2/abc.pdf")) {
            assertEquals("pdf-data", new String(in.readAllBytes(), StandardCharsets.UTF_8));
        }

        storage.deleteObject("users/1/products/2/abc.pdf");
        ArgumentCaptor<DeleteObjectRequest> delCap = ArgumentCaptor.forClass(DeleteObjectRequest.class);
        verify(s3).deleteObject(delCap.capture());
        assertEquals("users/1/products/2/abc.pdf", delCap.getValue().key());
    }

    @Test
    void throws404WhenCloudObjectMissing() {
        S3Client s3 = mock(S3Client.class);
        when(s3.getObject(any(GetObjectRequest.class)))
                .thenThrow(NoSuchKeyException.builder().message("missing").build());

        S3ReceiptStorageService storage = new S3ReceiptStorageService(s3, "fixtrack-private", "NEON_S3");
        FixTrackException ex = assertThrows(FixTrackException.class,
                () -> storage.getObject("users/1/products/2/missing.pdf"));
        assertEquals(404, ex.getStatus().value());
    }

    @Test
    void rejectsMissingCloudCredentialsAtStartup() {
        assertThrows(IllegalStateException.class, () -> new S3ReceiptStorageService(
                "NEON_S3", "https://example.neon.tech", "us-east-1", "", "key", "secret", true));
    }

    @Test
    void wrapsUploadErrorsInReceiptUploadException() {
        S3Client s3 = mock(S3Client.class);
        when(s3.putObject(any(PutObjectRequest.class), any(RequestBody.class)))
                .thenThrow(new RuntimeException("network down"));

        S3ReceiptStorageService storage = new S3ReceiptStorageService(s3, "fixtrack-private", "NEON_S3");
        assertThrows(ReceiptUploadException.class,
                () -> storage.putObject("users/1/products/2/abc.pdf", new byte[]{1, 2, 3}, "application/pdf"));
    }
}
