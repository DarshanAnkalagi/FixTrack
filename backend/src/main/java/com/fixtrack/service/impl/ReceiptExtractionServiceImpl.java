package com.fixtrack.service.impl;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fixtrack.dto.Dtos.ExtractedProductResponse;
import com.fixtrack.enumeration.ProductCategory;
import com.fixtrack.service.ReceiptExtractionService;
import com.fixtrack.util.ReceiptFileValidator;
import com.fixtrack.util.ReceiptFileValidator.ValidatedFile;
import com.fixtrack.util.ReceiptTextParser;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Extracts product metadata from uploaded receipts/invoices (PDF, PNG, JPG).
 * Pipeline:
 * 1) Gemini Multimodal AI (if GEMINI_API_KEY is configured)
 * 2) Apache PDFBox text extraction for digital PDFs
 * 3) Scanned PDF page rendering (PDFRenderer) + Linux Tesseract OCR (or Windows WinRT OCR on Windows)
 * 4) Rule-based ReceiptTextParser fallback + missing-field prompts for manual entry
 */
@Service
public class ReceiptExtractionServiceImpl implements ReceiptExtractionService {

    private static final Logger log = LoggerFactory.getLogger(ReceiptExtractionServiceImpl.class);
    private static final int MAX_SCANNED_PDF_PAGES = 2;

    private static final String EXTRACTION_PROMPT = """
            You extract product warranty registration fields from a purchase receipt or invoice.
            Return ONLY valid JSON with these exact keys (use null for any field not clearly present; never guess or invent data):
            {
              "name": string or null,
              "category": "ELECTRONICS" | "HOME_APPLIANCES" | "GADGETS" | "FURNITURE" | "OTHER",
              "brand": string or null,
              "model": string or null,
              "purchaseDate": "YYYY-MM-DD" or null,
              "purchasePrice": number or null,
              "warrantyMonths": integer or null
            }
            Convert years of warranty to months (e.g., 2 years -> 24).
            """;

    private final ObjectMapper mapper;
    private final String geminiApiKey;
    private final String geminiModel;
    private final String tesseractCmd;
    private final long maxFileBytes;
    private final HttpClient httpClient;

    public ReceiptExtractionServiceImpl(ObjectMapper mapper, String geminiApiKey, String geminiModel) {
        this(mapper, geminiApiKey, geminiModel, "tesseract", 2L * 1024L * 1024L);
    }

    @Autowired
    public ReceiptExtractionServiceImpl(
            ObjectMapper mapper,
            @Value("${app.ai.gemini-api-key:}") String geminiApiKey,
            @Value("${app.ai.gemini-model:gemini-2.5-flash}") String geminiModel,
            @Value("${app.ocr.tesseract-cmd:tesseract}") String tesseractCmd,
            @Value("${app.limits.max-file-bytes:2097152}") long maxFileBytes) {
        this.mapper = mapper;
        this.geminiApiKey = geminiApiKey == null ? "" : geminiApiKey.trim();
        this.geminiModel = geminiModel == null || geminiModel.isBlank() ? "gemini-2.5-flash" : geminiModel.trim();
        this.tesseractCmd = tesseractCmd == null || tesseractCmd.isBlank() ? "tesseract" : tesseractCmd.trim();
        this.maxFileBytes = maxFileBytes;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    @Override
    public ExtractedProductResponse extract(MultipartFile file) {
        ValidatedFile validated = ReceiptFileValidator.validateAndRead(file, maxFileBytes);
        byte[] bytes = validated.bytes();
        String mimeType = validated.mimeType();

        if (!geminiApiKey.isBlank()) {
            try {
                ExtractedProductResponse aiResult = extractWithGemini(bytes, mimeType);
                if (aiResult != null) {
                    return aiResult;
                }
            } catch (Exception ex) {
                log.warn("Gemini receipt extraction failed, falling back to local parser: {}", ex.getMessage());
            }
        }

        if ("application/pdf".equals(mimeType)) {
            String pdfText = extractPdfText(bytes);
            log.info("[FixTrack Extract] Digital PDF text length={}", pdfText.length());
            if (!pdfText.isBlank()) {
                return ReceiptTextParser.parse(pdfText, "LOCAL_PDF_PARSER");
            }
            String scannedPdfText = extractScannedPdfText(bytes);
            log.info("[FixTrack Extract] Scanned PDF OCR text length={}", scannedPdfText.length());
            if (!scannedPdfText.isBlank()) {
                return ReceiptTextParser.parse(scannedPdfText, "LOCAL_OCR_PARSER");
            }
            return ReceiptTextParser.parse("", "MANUAL_FALLBACK");
        }

        String ocrText = extractImageTextCrossPlatform(bytes, mimeType);
        log.info("[FixTrack Extract] Image OCR text length={}", ocrText.length());
        if (!ocrText.isBlank()) {
            return ReceiptTextParser.parse(ocrText, "LOCAL_OCR_PARSER");
        }
        return ReceiptTextParser.parse("", "MANUAL_FALLBACK");
    }

    public boolean isTesseractAvailable() {
        try {
            Process proc = new ProcessBuilder(tesseractCmd, "--version")
                    .redirectErrorStream(true)
                    .start();
            return proc.waitFor(5, TimeUnit.SECONDS) && proc.exitValue() == 0;
        } catch (Exception ex) {
            return false;
        }
    }

    private ExtractedProductResponse extractWithGemini(byte[] bytes, String mimeType)
            throws IOException, InterruptedException {
        String base64 = Base64.getEncoder().encodeToString(bytes);
        Map<String, Object> payload = Map.of(
                "contents", List.of(Map.of(
                        "parts", List.of(
                                Map.of("text", EXTRACTION_PROMPT),
                                Map.of("inline_data", Map.of(
                                        "mime_type", mimeType,
                                        "data", base64
                                ))
                        )
                )),
                "generationConfig", Map.of("response_mime_type", "application/json")
        );

        String url = "https://generativelanguage.googleapis.com/v1beta/models/"
                + geminiModel + ":generateContent?key=" + geminiApiKey;

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .timeout(Duration.ofSeconds(25))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(payload)))
                .build();

        HttpResponse<String> resp = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (resp.statusCode() < 200 || resp.statusCode() >= 300) {
            throw new IOException("Gemini API returned HTTP " + resp.statusCode());
        }

        JsonNode root = mapper.readTree(resp.body());
        String jsonText = root.path("candidates").path(0).path("content").path("parts").path(0).path("text").asText("");
        if (jsonText.isBlank()) {
            return null;
        }
        jsonText = jsonText.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "").trim();
        JsonNode node = mapper.readTree(jsonText);

        String name = nullableText(node, "name");
        ProductCategory category = parseCategory(nullableText(node, "category"));
        String brand = nullableText(node, "brand");
        String model = nullableText(node, "model");
        LocalDate purchaseDate = parsePastOrPresentDate(nullableText(node, "purchaseDate"));
        BigDecimal purchasePrice = parseNonNegativePrice(node.get("purchasePrice"));
        Integer warrantyMonths = parseWarrantyMonths(node.get("warrantyMonths"));

        List<String> missing = ReceiptTextParser.computeMissingFields(
                name, brand, model, purchaseDate, purchasePrice, warrantyMonths);
        String summary = missing.isEmpty()
                ? "AI extracted all product details from your receipt."
                : "AI extracted available fields. Please fill missing fields manually: " + String.join(", ", missing);

        return new ExtractedProductResponse(
                name, category, brand, model, purchaseDate, purchasePrice, warrantyMonths,
                "GEMINI_AI", missing, summary
        );
    }

    private String extractPdfText(byte[] bytes) {
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(doc);
        } catch (IOException ex) {
            log.warn("PDFBox could not read PDF text: {}", ex.getMessage());
            return "";
        }
    }

    private String extractScannedPdfText(byte[] bytes) {
        StringBuilder combined = new StringBuilder();
        try (PDDocument doc = Loader.loadPDF(bytes)) {
            PDFRenderer renderer = new PDFRenderer(doc);
            int pages = Math.min(doc.getNumberOfPages(), MAX_SCANNED_PDF_PAGES);
            for (int page = 0; page < pages; page++) {
                BufferedImage img = renderer.renderImageWithDPI(page, 200f, ImageType.RGB);
                try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
                    ImageIO.write(img, "png", out);
                    String pageText = extractImageTextCrossPlatform(out.toByteArray(), "image/png");
                    if (!pageText.isBlank()) {
                        if (combined.length() > 0) combined.append('\n');
                        combined.append(pageText);
                    }
                }
            }
        } catch (IOException ex) {
            log.warn("Scanned PDF rendering failed: {}", ex.getMessage());
        }
        return combined.toString();
    }

    protected String extractImageTextCrossPlatform(byte[] bytes, String mimeType) {
        String tesseractText = extractImageTextTesseract(bytes, mimeType);
        if (!tesseractText.isBlank()) {
            return tesseractText;
        }
        return extractImageTextWindowsOcr(bytes, mimeType);
    }

    private String extractImageTextTesseract(byte[] bytes, String mimeType) {
        String ext = "image/png".equals(mimeType) ? ".png" : ".jpg";
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile("fixtrack-tess-", ext);
            Files.write(tempFile, bytes);

            ProcessBuilder pb = new ProcessBuilder(
                    tesseractCmd,
                    tempFile.toAbsolutePath().toString(),
                    "stdout",
                    "-l", "eng",
                    "--psm", "6"
            );
            pb.redirectErrorStream(false);
            Process proc = pb.start();
            boolean finished = proc.waitFor(20, TimeUnit.SECONDS);
            if (!finished) {
                proc.destroyForcibly();
                log.warn("Tesseract OCR timed out");
                return "";
            }
            if (proc.exitValue() != 0) {
                String err = new String(proc.getErrorStream().readAllBytes(), StandardCharsets.UTF_8).trim();
                log.debug("Tesseract OCR exited with {}: {}", proc.exitValue(), err);
                return "";
            }
            return new String(proc.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        } catch (IOException ex) {
            // Expected when tesseract binary is not installed (e.g. local Windows without tesseract)
            log.debug("Tesseract CLI unavailable: {}", ex.getMessage());
            return "";
        } catch (Exception ex) {
            log.warn("Tesseract OCR failed: {}", ex.getMessage());
            return "";
        } finally {
            deleteQuietly(tempFile);
        }
    }

    private String extractImageTextWindowsOcr(byte[] bytes, String mimeType) {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT);
        if (!os.contains("win")) {
            return "";
        }
        String ext = "image/png".equals(mimeType) ? ".png" : ".jpg";
        Path tempFile = null;
        try {
            tempFile = Files.createTempFile("fixtrack-ocr-", ext);
            Files.write(tempFile, bytes);

            String psScript = String.join("\n",
                    "$ErrorActionPreference = 'Stop'",
                    "Add-Type -AssemblyName System.Runtime.WindowsRuntime",
                    "$asTask = ([System.WindowsRuntimeSystemExtensions].GetMethods() | Where-Object { $_.Name -eq 'AsTask' -and $_.GetParameters().Count -eq 1 -and $_.GetParameters()[0].ParameterType.Name -eq 'IAsyncOperation`1' })[0]",
                    "Function Await($t, $r) { $n = $asTask.MakeGenericMethod($r).Invoke($null, @($t)); $n.Wait(-1) | Out-Null; $n.Result }",
                    "[Windows.Storage.StorageFile, Windows.Storage, ContentType=WindowsRuntime] | Out-Null",
                    "[Windows.Graphics.Imaging.BitmapDecoder, Windows.Graphics.Imaging, ContentType=WindowsRuntime] | Out-Null",
                    "[Windows.Media.Ocr.OcrEngine, Windows.Media.Ocr, ContentType=WindowsRuntime] | Out-Null",
                    "$eng = [Windows.Media.Ocr.OcrEngine]::TryCreateFromUserProfileLanguages()",
                    "if (-not $eng) { exit 0 }",
                    "$f = Await ([Windows.Storage.StorageFile]::GetFileFromPathAsync($env:FIXTRACK_OCR_FILE)) ([Windows.Storage.StorageFile])",
                    "$s = Await ($f.OpenAsync([Windows.Storage.FileAccessMode]::Read)) ([Windows.Storage.Streams.IRandomAccessStream])",
                    "$d = Await ([Windows.Graphics.Imaging.BitmapDecoder]::CreateAsync($s)) ([Windows.Graphics.Imaging.BitmapDecoder])",
                    "$b = Await ($d.GetSoftwareBitmapAsync()) ([Windows.Graphics.Imaging.SoftwareBitmap])",
                    "$res = Await ($eng.RecognizeAsync($b)) ([Windows.Media.Ocr.OcrResult])",
                    "$s.Dispose()",
                    "($res.Lines | ForEach-Object { $_.Text }) -join \"`n\""
            );

            String encoded = Base64.getEncoder().encodeToString(psScript.getBytes(StandardCharsets.UTF_16LE));
            ProcessBuilder pb = new ProcessBuilder(
                    "powershell.exe", "-NoProfile", "-NonInteractive", "-EncodedCommand", encoded);
            pb.environment().put("FIXTRACK_OCR_FILE", tempFile.toAbsolutePath().toString());
            pb.redirectErrorStream(true);
            Process proc = pb.start();
            boolean finished = proc.waitFor(15, TimeUnit.SECONDS);
            if (!finished) {
                proc.destroyForcibly();
                return "";
            }
            String output = new String(proc.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            if (proc.exitValue() != 0) {
                log.warn("Local Windows OCR exited with {}: {}", proc.exitValue(), output);
                return "";
            }
            return output;
        } catch (Exception ex) {
            log.warn("Local Windows OCR failed: {}", ex.getMessage());
            return "";
        } finally {
            deleteQuietly(tempFile);
        }
    }

    private static void deleteQuietly(Path path) {
        if (path != null) {
            try {
                Files.deleteIfExists(path);
            } catch (IOException ignored) {
            }
        }
    }

    private String nullableText(JsonNode node, String field) {
        JsonNode child = node.get(field);
        if (child == null || child.isNull()) return null;
        String val = child.asText("").trim();
        return val.isEmpty() || "null".equalsIgnoreCase(val) ? null : val;
    }

    private ProductCategory parseCategory(String raw) {
        if (raw == null) return ProductCategory.OTHER;
        try {
            return ProductCategory.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return ProductCategory.OTHER;
        }
    }

    private LocalDate parsePastOrPresentDate(String raw) {
        if (raw == null) return null;
        try {
            LocalDate d = LocalDate.parse(raw.trim());
            return d.isAfter(LocalDate.now()) ? null : d;
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private BigDecimal parseNonNegativePrice(JsonNode node) {
        if (node == null || node.isNull()) return null;
        try {
            BigDecimal val = new BigDecimal(node.asText().replace(",", "").trim());
            return val.signum() >= 0 ? val : null;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Integer parseWarrantyMonths(JsonNode node) {
        if (node == null || node.isNull() || !node.canConvertToInt()) return null;
        int m = node.asInt();
        return (m >= 0 && m <= 600) ? m : null;
    }
}
