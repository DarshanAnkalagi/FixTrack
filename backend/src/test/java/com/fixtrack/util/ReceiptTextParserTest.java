package com.fixtrack.util;

import com.fixtrack.dto.Dtos.ExtractedProductResponse;
import com.fixtrack.enumeration.ProductCategory;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;

class ReceiptTextParserTest {

    @Test
    void extractsFullProductDetailsFromInvoiceText() {
        String invoice = """
                Croma Retail Invoice
                Invoice Date: 15-11-2026
                Product: Samsung Crystal 4K Smart TV
                Model: UA43AU7700
                Warranty: 2 Years Manufacturer Warranty
                Subtotal: Rs. 27,118.64
                GST: Rs. 4,881.36
                Grand Total: ₹32,000.00
                """;

        ExtractedProductResponse res = ReceiptTextParser.parse(invoice, "LOCAL_PDF_PARSER");

        assertEquals("Samsung Crystal 4K Smart TV", res.name());
        assertEquals(ProductCategory.ELECTRONICS, res.category());
        assertEquals("Samsung", res.brand());
        assertEquals("UA43AU7700", res.model());
        assertEquals(LocalDate.of(2026, 11, 15), res.purchaseDate());
        assertEquals(new BigDecimal("32000.00"), res.purchasePrice());
        assertEquals(24, res.warrantyMonths());
        assertTrue(res.missingFields().isEmpty());
    }

    @Test
    void reportsMissingFieldsWhenWarrantyAndModelAbsent() {
        String partial = """
                Dyson Store Receipt
                Date: 2026-12-01
                Dyson V15 Vacuum Cleaner
                Total Amount: INR 45,900
                """;

        ExtractedProductResponse res = ReceiptTextParser.parse(partial, "LOCAL_OCR_PARSER");

        assertEquals("Dyson", res.brand());
        assertEquals(ProductCategory.HOME_APPLIANCES, res.category());
        assertEquals(LocalDate.of(2026, 12, 1), res.purchaseDate());
        assertEquals(new BigDecimal("45900"), res.purchasePrice());
        assertNull(res.warrantyMonths());
        assertTrue(res.missingFields().contains("Warranty duration"));
    }

    @Test
    void extractsTwoDigitDateAndIndianMobileBillFields() {
        String mobileBill = """
                MOHANKHEDA MOBILE STORE
                Date: 26/12/25
                Company Name: Nothing
                Model No.: 3a 8/128
                Warranty: one yr
                G. TOTAL: 25000/-
                """;

        ExtractedProductResponse res = ReceiptTextParser.parse(mobileBill, "LOCAL_OCR_PARSER");

        assertEquals("Nothing", res.brand());
        assertEquals(ProductCategory.ELECTRONICS, res.category());
        assertEquals("3a 8/128", res.model());
        assertEquals(LocalDate.of(2025, 12, 26), res.purchaseDate());
        assertEquals(new BigDecimal("25000"), res.purchasePrice());
        assertEquals(12, res.warrantyMonths());
    }
}
