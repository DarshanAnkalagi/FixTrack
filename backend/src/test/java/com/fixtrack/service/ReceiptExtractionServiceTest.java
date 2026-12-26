package com.fixtrack.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fixtrack.dto.Dtos.ExtractedProductResponse;
import com.fixtrack.enumeration.ProductCategory;
import com.fixtrack.exception.ReceiptUploadException;
import com.fixtrack.service.impl.ReceiptExtractionServiceImpl;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.pdfbox.pdmodel.graphics.image.LosslessFactory;
import org.apache.pdfbox.pdmodel.graphics.image.PDImageXObject;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ReceiptExtractionServiceTest {

    private final ReceiptExtractionServiceImpl service =
            new ReceiptExtractionServiceImpl(new ObjectMapper(), "", "gemini-2.5-flash");

    @Test
    void extractsFieldsFromGeneratedPdfReceipt() throws Exception {
        byte[] pdfBytes;
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.setLeading(16f);
                cs.newLineAtOffset(50, 720);
                cs.showText("Amazon India Tax Invoice");
                cs.newLine();
                cs.showText("Invoice Date: 10/11/2026");
                cs.newLine();
                cs.showText("Product: Sony WH-1000XM5 Headphones");
                cs.newLine();
                cs.showText("Warranty: 12 Months Warranty");
                cs.newLine();
                cs.showText("Grand Total: Rs. 24,990.00");
                cs.endText();
            }
            doc.save(out);
            pdfBytes = out.toByteArray();
        }

        MockMultipartFile file = new MockMultipartFile(
                "file", "sony-invoice.pdf", "application/pdf", pdfBytes);

        ExtractedProductResponse res = service.extract(file);

        assertEquals("LOCAL_PDF_PARSER", res.extractionMethod());
        assertEquals("Sony WH-1000XM5 Headphones", res.name());
        assertEquals("Sony", res.brand());
        assertEquals(ProductCategory.GADGETS, res.category());
        assertEquals(LocalDate.of(2026, 11, 10), res.purchaseDate());
        assertEquals(new BigDecimal("24990.00"), res.purchasePrice());
        assertEquals(12, res.warrantyMonths());
    }

    @Test
    void extractsFieldsFromScannedImageOnlyPdfUsingRendererOcrPipeline() throws Exception {
        // Build an image-only PDF with zero embedded text layer
        BufferedImage img = new BufferedImage(600, 300, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 600, 300);
        g.setColor(Color.BLACK);
        g.setFont(new Font("SansSerif", Font.BOLD, 24));
        g.drawString("Samsung India Invoice", 30, 60);
        g.drawString("Product: Samsung Galaxy S24", 30, 110);
        g.drawString("Grand Total: Rs. 74,999.00", 30, 160);
        g.dispose();

        byte[] scannedPdfBytes;
        try (PDDocument doc = new PDDocument(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            PDImageXObject pdImage = LosslessFactory.createFromImage(doc, img);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.drawImage(pdImage, 20, 400, 500, 250);
            }
            doc.save(out);
            scannedPdfBytes = out.toByteArray();
        }

        // Stub OCR hook so test verifies PDFRenderer invocation deterministically across OSes
        ReceiptExtractionServiceImpl scannedService = new ReceiptExtractionServiceImpl(
                new ObjectMapper(), "", "gemini-2.5-flash", "tesseract", 2L * 1024L * 1024L) {
            @Override
            protected String extractImageTextCrossPlatform(byte[] bytes, String mimeType) {
                assertEquals("image/png", mimeType);
                assertTrue(bytes.length > 100);
                return "Samsung India Invoice\nDate: 10/12/2026\nProduct: Samsung Galaxy S24\nWarranty: 12 Months\nGrand Total: Rs. 74,999.00";
            }
        };

        MockMultipartFile file = new MockMultipartFile(
                "file", "scanned-bill.pdf", "application/pdf", scannedPdfBytes);
        ExtractedProductResponse res = scannedService.extract(file);

        assertEquals("LOCAL_OCR_PARSER", res.extractionMethod());
        assertEquals("Samsung", res.brand());
        assertEquals(new BigDecimal("74999.00"), res.purchasePrice());
        assertEquals(12, res.warrantyMonths());
    }

    @Test
    void rejectsUnsupportedFileTypesAndSpoofedMagicBytes() {
        MockMultipartFile bad = new MockMultipartFile(
                "file", "notes.txt", "text/plain", "hello".getBytes());
        assertThrows(ReceiptUploadException.class, () -> service.extract(bad));

        MockMultipartFile spoofedPdf = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "not-actually-a-pdf".getBytes());
        assertThrows(ReceiptUploadException.class, () -> service.extract(spoofedPdf));
    }
}
