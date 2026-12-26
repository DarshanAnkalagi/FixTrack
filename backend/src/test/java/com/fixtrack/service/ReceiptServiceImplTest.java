package com.fixtrack.service;

import com.fixtrack.dto.Dtos.ReceiptResponse;
import com.fixtrack.dto.Dtos.UserStorageUsageResponse;
import com.fixtrack.entity.Product;
import com.fixtrack.entity.User;
import com.fixtrack.enumeration.ProductCategory;
import com.fixtrack.enumeration.SecurityQuestion;
import com.fixtrack.exception.ReceiptUploadException;
import com.fixtrack.repository.ProductRepository;
import com.fixtrack.repository.ReceiptRepository;
import com.fixtrack.service.ReceiptStorageService.StoredObject;
import com.fixtrack.service.impl.ReceiptServiceImpl;
import com.fixtrack.util.ActivityLog;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReceiptServiceImplTest {

    @Mock
    private ReceiptRepository receipts;
    @Mock
    private ProductRepository products;
    @Mock
    private ReceiptStorageService storage;

    private Product sampleOwnedProduct(String email) {
        User owner = new User("Darshan", email, "hash", SecurityQuestion.BIRTH_CITY, "hash");
        owner.setId(7L);
        Product p = new Product("MacBook", ProductCategory.ELECTRONICS, "Apple", "M3",
                LocalDate.of(2026, 1, 1), new BigDecimal("100000"));
        p.setId(11L);
        p.setOwner(owner);
        return p;
    }

    private MockMultipartFile validPdf(int sizeBytes) {
        byte[] content = new byte[Math.max(sizeBytes, 16)];
        byte[] hdr = "%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII);
        System.arraycopy(hdr, 0, content, 0, hdr.length);
        return new MockMultipartFile("file", "bill.pdf", "application/pdf", content);
    }

    @Test
    void enforcesMaxDocumentsPerUserQuotaWithoutDeletingExisting() {
        ReceiptServiceImpl service = new ReceiptServiceImpl(
                receipts, products, storage, new ActivityLog(),
                2_097_152L, 20L, 41_943_040L, 2_147_483_648L);
        String email = "darshan@example.com";
        when(products.findByIdAndOwnerEmail(11L, email)).thenReturn(Optional.of(sampleOwnedProduct(email)));
        when(receipts.countByProductOwnerEmail(email)).thenReturn(20L);

        ReceiptUploadException ex = assertThrows(ReceiptUploadException.class,
                () -> service.upload(email, 11L, validPdf(1024)));
        assertEquals(413, ex.getStatus().value());
        assertTrue(ex.getMessage().contains("20 documents"));
        verify(storage, never()).putObject(anyString(), any(), anyString());
        verify(storage, never()).deleteObject(anyString());
    }

    @Test
    void enforcesGlobalStorageTargetWithoutDeletingExisting() {
        ReceiptServiceImpl service = new ReceiptServiceImpl(
                receipts, products, storage, new ActivityLog(),
                2_097_152L, 20L, 41_943_040L, 10_000L);
        String email = "darshan@example.com";
        when(products.findByIdAndOwnerEmail(11L, email)).thenReturn(Optional.of(sampleOwnedProduct(email)));
        when(receipts.countByProductOwnerEmail(email)).thenReturn(1L);
        when(receipts.sumSizeByOwnerEmail(email)).thenReturn(1000L);
        when(receipts.sumTotalSize()).thenReturn(9500L);

        ReceiptUploadException ex = assertThrows(ReceiptUploadException.class,
                () -> service.upload(email, 11L, validPdf(1024)));
        assertEquals(507, ex.getStatus().value());
        verify(storage, never()).putObject(anyString(), any(), anyString());
        verify(storage, never()).deleteObject(anyString());
    }

    @Test
    void rollsBackCloudObjectIfDatabaseSaveFails() {
        ReceiptServiceImpl service = new ReceiptServiceImpl(
                receipts, products, storage, new ActivityLog(),
                2_097_152L, 20L, 41_943_040L, 2_147_483_648L);
        String email = "darshan@example.com";
        when(products.findByIdAndOwnerEmail(11L, email)).thenReturn(Optional.of(sampleOwnedProduct(email)));
        when(receipts.countByProductOwnerEmail(email)).thenReturn(0L);
        when(receipts.sumSizeByOwnerEmail(email)).thenReturn(0L);
        when(receipts.sumTotalSize()).thenReturn(0L);
        when(storage.putObject(anyString(), any(), eq("application/pdf")))
                .thenReturn(new StoredObject("users/7/products/11/abc.pdf", "NEON_S3", "fixtrack-private"));
        when(receipts.save(any())).thenThrow(new RuntimeException("DB connection lost"));

        assertThrows(RuntimeException.class, () -> service.upload(email, 11L, validPdf(256)));
        verify(storage).deleteObject("users/7/products/11/abc.pdf");
    }

    @Test
    void returnsUserStorageUsageSummary() {
        ReceiptServiceImpl service = new ReceiptServiceImpl(
                receipts, products, storage, new ActivityLog(),
                2_097_152L, 20L, 41_943_040L, 2_147_483_648L);
        when(receipts.countByProductOwnerEmail("a@b.com")).thenReturn(4L);
        when(receipts.sumSizeByOwnerEmail("a@b.com")).thenReturn(512_000L);

        UserStorageUsageResponse usage = service.getUserStorageUsage("a@b.com");
        assertEquals(4L, usage.documentCount());
        assertEquals(20L, usage.maxDocumentsPerUser());
        assertEquals(512_000L, usage.usedBytes());
        assertEquals(2_097_152L, usage.maxFileBytes());
    }

    @Test
    void uploadsSuccessfullyAndPopulatesCloudMetadata() {
        ReceiptServiceImpl service = new ReceiptServiceImpl(
                receipts, products, storage, new ActivityLog(),
                2_097_152L, 20L, 41_943_040L, 2_147_483_648L);
        String email = "darshan@example.com";
        when(products.findByIdAndOwnerEmail(11L, email)).thenReturn(Optional.of(sampleOwnedProduct(email)));
        when(receipts.countByProductOwnerEmail(email)).thenReturn(1L);
        when(receipts.sumSizeByOwnerEmail(email)).thenReturn(1024L);
        when(receipts.sumTotalSize()).thenReturn(1024L);
        when(storage.putObject(anyString(), any(), eq("application/pdf")))
                .thenReturn(new StoredObject("users/7/products/11/test.pdf", "NEON_S3", "fixtrack-private"));
        when(receipts.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ReceiptResponse resp = service.upload(email, 11L, validPdf(512));
        assertEquals("bill.pdf", resp.originalName());
        assertEquals(512L, resp.size());
    }
}
