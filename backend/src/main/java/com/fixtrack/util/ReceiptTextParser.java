package com.fixtrack.util;

import com.fixtrack.dto.Dtos.ExtractedProductResponse;
import com.fixtrack.enumeration.ProductCategory;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Rule-based receipt/invoice text parser used as the offline Java fallback when
 * Gemini AI is not configured (or fails), and to compute missing-field hints.
 */
public final class ReceiptTextParser {

    private static final Map<String, ProductCategory> BRAND_CATEGORIES = new LinkedHashMap<>();
    static {
        BRAND_CATEGORIES.put("Apple", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Samsung", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Sony", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Dell", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("HP", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Lenovo", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Asus", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Acer", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("MSI", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("OnePlus", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Nothing", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Xiaomi", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Redmi", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Realme", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Vivo", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Oppo", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("iQOO", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Poco", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Google", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Motorola", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Canon", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("Nikon", ProductCategory.ELECTRONICS);
        BRAND_CATEGORIES.put("boAt", ProductCategory.GADGETS);
        BRAND_CATEGORIES.put("JBL", ProductCategory.GADGETS);
        BRAND_CATEGORIES.put("Noise", ProductCategory.GADGETS);
        BRAND_CATEGORIES.put("Garmin", ProductCategory.GADGETS);
        BRAND_CATEGORIES.put("Fitbit", ProductCategory.GADGETS);
        BRAND_CATEGORIES.put("LG", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Whirlpool", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Bosch", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Philips", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Dyson", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("IFB", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Godrej", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Haier", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Voltas", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Panasonic", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Prestige", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Bajaj", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("Havells", ProductCategory.HOME_APPLIANCES);
        BRAND_CATEGORIES.put("IKEA", ProductCategory.FURNITURE);
        BRAND_CATEGORIES.put("Wakefit", ProductCategory.FURNITURE);
        BRAND_CATEGORIES.put("Pepperfry", ProductCategory.FURNITURE);
        BRAND_CATEGORIES.put("Nilkamal", ProductCategory.FURNITURE);
    }

    private static final List<DateTimeFormatter> DATE_FORMATTERS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("dd/MM/yyyy"),
            DateTimeFormatter.ofPattern("d/M/yyyy"),
            DateTimeFormatter.ofPattern("dd-MM-yyyy"),
            DateTimeFormatter.ofPattern("d-M-yyyy"),
            DateTimeFormatter.ofPattern("dd.MM.yyyy"),
            DateTimeFormatter.ofPattern("dd/MM/yy"),
            DateTimeFormatter.ofPattern("d/M/yy"),
            DateTimeFormatter.ofPattern("dd-MM-yy"),
            DateTimeFormatter.ofPattern("d-M-yy"),
            new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMM yyyy").toFormatter(Locale.ENGLISH),
            new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d MMMM yyyy").toFormatter(Locale.ENGLISH),
            new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("d-MMM-yyyy").toFormatter(Locale.ENGLISH),
            new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("MMM d, yyyy").toFormatter(Locale.ENGLISH),
            new DateTimeFormatterBuilder().parseCaseInsensitive().appendPattern("MMMM d, yyyy").toFormatter(Locale.ENGLISH)
    );

    private static final Pattern DATE_PATTERN = Pattern.compile(
            "\\b(\\d{4}-\\d{2}-\\d{2}|\\d{1,2}[/.-]\\d{1,2}[/.-]\\d{2,4}|\\d{1,2}[\\s-][A-Za-z]{3,9}[\\s-]\\d{4}|[A-Za-z]{3,9}\\s+\\d{1,2},\\s*\\d{4})\\b"
    );

    private static final Pattern TOTAL_PRICE_LINE = Pattern.compile(
            "(?i)(g\\.?\\s*total|grand\\s*total|total\\s*amount|amount\\s*paid|net\\s*payable|net\\s*amount|bill\\s*amount|invoice\\s*total|total\\s*price|(?<!sub)\\btotal)[ \\t]*[:\\-]?[ \\t]*(?:₹|rs\\.?|inr)?[ \\t]*([0-9][0-9,]{0,10}(?:\\.[0-9]{1,2})?)(?:\\s*/-)?"
    );

    private static final Pattern CURRENCY_PRICE = Pattern.compile(
            "(?i)(?:₹|rs\\.?|inr)\\s*([0-9][0-9,]{0,10}(?:\\.[0-9]{1,2})?)(?:\\s*/-)?"
    );

    private static final Pattern SLASH_DASH_PRICE = Pattern.compile(
            "\\b([0-9][0-9,]{1,9}(?:\\.[0-9]{1,2})?)\\s*/-"
    );

    private static final Pattern WARRANTY_YEARS = Pattern.compile(
            "(?i)(?:(\\d{1,2})\\s*(?:year|years|yr|yrs)\\s*(?:of\\s*)?(?:manufacturer\\s*|std\\.?\\s*|service\\s*)?warranty|warranty(?:\\s*starts\\s*from|\\s*period)?\\s*[:\\-]?\\s*(\\d{1,2})\\s*(?:year|years|yr|yrs))"
    );

    private static final Pattern WARRANTY_MONTHS = Pattern.compile(
            "(?i)(?:(\\d{1,3})\\s*(?:month|months|mo|mos)\\s*(?:of\\s*)?(?:manufacturer\\s*|service\\s*)?warranty|warranty(?:\\s*starts\\s*from|\\s*period)?\\s*[:\\-]?\\s*(\\d{1,3})\\s*(?:month|months|mo|mos))"
    );

    private static final Pattern WARRANTY_WORD_YEARS = Pattern.compile(
            "(?i)\\b(one|two|three|four|five)\\s+(?:year|years|yr|yrs)\\b"
    );

    private static final Pattern LABELED_PRODUCT = Pattern.compile(
            "(?i)^(?:product(?:\\s*name)?|item(?:\\s*name)?|description)\\s*[:\\-]\\s*(.+)$"
    );

    private static final Pattern LABELED_BRAND = Pattern.compile(
            "(?i)^(?:brand|company(?:\\s*name)?|make)\\s*[:\\-]\\s*([A-Za-z0-9 &\\-]{2,40})$"
    );

    private static final Pattern LABELED_MODEL = Pattern.compile(
            "(?i)^(?:model(?:\\s*(?:no\\.?|number|name))?)\\s*[:\\-]\\s*([A-Za-z0-9\\-/ ]{2,40})$"
    );

    private static final Pattern MODEL_TOKEN = Pattern.compile(
            "\\b([A-Z]{1,4}[0-9]{1,5}[A-Z0-9\\-]{0,8}|[A-Z]{2,5}-[A-Z0-9\\-]{2,12}|M[1-4](?:\\s*(?:Pro|Max))?|[0-9]{1,2}[a-zA-Z]{1,2}(?:\\s*\\d+/\\d+)?)\\b"
    );

    private ReceiptTextParser() {}

    public static ExtractedProductResponse parse(String rawText, String extractionMethod) {
        if (rawText == null || rawText.isBlank()) {
            return new ExtractedProductResponse(
                    null, ProductCategory.OTHER, null, null, null, null, null,
                    extractionMethod,
                    computeMissingFields(null, null, null, null, null, null),
                    "Could not read text from this file. Please enter the product details manually."
            );
        }

        String[] lines = rawText.split("\\R");
        String brand = extractBrand(lines, rawText);
        ProductCategory category = inferCategory(rawText, brand);
        String name = extractProductName(lines, brand, category);
        String model = extractModel(lines, name);
        LocalDate purchaseDate = extractPurchaseDate(lines, rawText, LocalDate.now());
        BigDecimal purchasePrice = extractPurchasePrice(lines, rawText);
        Integer warrantyMonths = extractWarrantyMonths(rawText);

        List<String> missing = computeMissingFields(name, brand, model, purchaseDate, purchasePrice, warrantyMonths);
        String summary = missing.isEmpty()
                ? "All product details were extracted from your receipt."
                : "Extracted available fields. Please verify or manually fill missing fields: " + String.join(", ", missing);

        return new ExtractedProductResponse(
                name, category, brand, model, purchaseDate, purchasePrice, warrantyMonths,
                extractionMethod, missing, summary
        );
    }

    public static List<String> computeMissingFields(String name, String brand, String model,
                                                    LocalDate purchaseDate, BigDecimal purchasePrice,
                                                    Integer warrantyMonths) {
        List<String> missing = new ArrayList<>();
        if (isBlank(name)) missing.add("Product name");
        if (isBlank(brand)) missing.add("Brand");
        if (isBlank(model)) missing.add("Model");
        if (purchaseDate == null) missing.add("Purchase date");
        if (purchasePrice == null) missing.add("Purchase price");
        if (warrantyMonths == null) missing.add("Warranty duration");
        return missing;
    }

    private static String extractBrand(String[] lines, String text) {
        for (String rawLine : lines) {
            Matcher m = LABELED_BRAND.matcher(rawLine.trim());
            if (m.find()) {
                String candidate = m.group(1).trim();
                if (!candidate.isEmpty()) return candidate;
            }
        }
        for (String brand : BRAND_CATEGORIES.keySet()) {
            Pattern p = Pattern.compile("\\b" + Pattern.quote(brand) + "\\b", Pattern.CASE_INSENSITIVE);
            if (p.matcher(text).find()) {
                return brand;
            }
        }
        return null;
    }

    private static ProductCategory inferCategory(String text, String brand) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (containsAny(lower, "washing machine", "refrigerator", "fridge", "microwave", "vacuum",
                "air conditioner", "ac ", "mixer", "grinder", "geyser", "dishwasher", "oven", "purifier")) {
            return ProductCategory.HOME_APPLIANCES;
        }
        if (containsAny(lower, "smartwatch", "watch", "earbuds", "airpods", "headphone", "speaker",
                "power bank", "powerbank", "band", "tracker")) {
            return ProductCategory.GADGETS;
        }
        if (containsAny(lower, "sofa", "chair", "table", "desk", "mattress", "bed", "wardrobe", "bookshelf")) {
            return ProductCategory.FURNITURE;
        }
        if (containsAny(lower, "laptop", "macbook", "notebook", "television", "smart tv", "tv",
                "phone", "iphone", "smartphone", "mobile", "handset", "tablet", "ipad", "monitor", "printer", "camera")) {
            return ProductCategory.ELECTRONICS;
        }
        if (brand != null && BRAND_CATEGORIES.containsKey(brand)) {
            return BRAND_CATEGORIES.get(brand);
        }
        return ProductCategory.OTHER;
    }

    private static String extractProductName(String[] lines, String brand, ProductCategory category) {
        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.isEmpty()) continue;
            Matcher m = LABELED_PRODUCT.matcher(line);
            if (m.find()) {
                String candidate = cleanProductLine(m.group(1));
                if (!candidate.isEmpty()) return candidate;
            }
        }

        for (String rawLine : lines) {
            String line = rawLine.trim();
            if (line.length() < 4 || line.length() > 90) continue;
            String lower = line.toLowerCase(Locale.ROOT);
            if (containsAny(lower, "invoice", "tax", "gst", "total", "subtotal", "address", "phone",
                    "email", "date", "qty", "price", "receipt", "thank", "bill to", "ship to", "sold by",
                    "store", "shoppee", "shop no", "complex", "road", "warranty", "conditions", "signature")) {
                continue;
            }
            if ((brand != null && lower.contains(brand.toLowerCase(Locale.ROOT)))
                    || containsAny(lower, "tv", "laptop", "macbook", "iphone", "smartphone", "watch",
                    "vacuum", "washer", "washing machine", "fridge", "refrigerator", "monitor", "headphone")) {
                String candidate = cleanProductLine(line);
                if (!candidate.isEmpty()) return candidate;
            }
        }
        if (brand != null) {
            return category == ProductCategory.OTHER ? brand : brand + " " + category.getDisplayLabel();
        }
        return null;
    }

    private static String cleanProductLine(String line) {
        String cleaned = line.replaceAll("(?i)(?:₹|rs\\.?|inr)\\s*[0-9,]+(?:\\.\\d{1,2})?", "")
                .replaceAll("\\s{2,}", " ")
                .trim();
        if (cleaned.length() > 80) {
            cleaned = cleaned.substring(0, 80).trim();
        }
        return cleaned;
    }

    private static String extractModel(String[] lines, String productName) {
        for (String rawLine : lines) {
            Matcher m = LABELED_MODEL.matcher(rawLine.trim());
            if (m.find()) {
                return m.group(1).trim();
            }
        }
        if (productName != null) {
            Matcher m = MODEL_TOKEN.matcher(productName);
            if (m.find()) {
                return m.group(1).trim();
            }
        }
        return null;
    }

    private static LocalDate extractPurchaseDate(String[] lines, String fullText, LocalDate today) {
        for (String rawLine : lines) {
            String lower = rawLine.toLowerCase(Locale.ROOT);
            if (containsAny(lower, "invoice date", "purchase date", "order date", "bill date", "date")) {
                LocalDate parsed = findDateInText(rawLine, today);
                if (parsed != null) return parsed;
            }
        }
        return findDateInText(fullText, today);
    }

    private static LocalDate findDateInText(String text, LocalDate today) {
        Matcher m = DATE_PATTERN.matcher(text);
        while (m.find()) {
            String token = m.group(1).trim().replaceAll("\\s+", " ");
            for (DateTimeFormatter fmt : DATE_FORMATTERS) {
                try {
                    LocalDate d = LocalDate.parse(token, fmt);
                    if (!d.isAfter(today) && d.getYear() >= 2000) {
                        return d;
                    }
                } catch (DateTimeParseException ignored) {
                    // Try next format
                }
            }
        }
        return null;
    }

    private static BigDecimal extractPurchasePrice(String[] lines, String fullText) {
        BigDecimal bestLabeled = null;
        for (String rawLine : lines) {
            String lower = rawLine.toLowerCase(Locale.ROOT);
            if (containsAny(lower, "subtotal", "tax", "gst", "cgst", "sgst", "igst", "discount", "cell", "imei", "gstin")) {
                continue;
            }
            Matcher m = TOTAL_PRICE_LINE.matcher(rawLine);
            if (m.find()) {
                BigDecimal val = parseAmount(m.group(2));
                if (val != null && (bestLabeled == null || val.compareTo(bestLabeled) > 0)) {
                    bestLabeled = val;
                }
            }
        }
        if (bestLabeled != null) {
            return bestLabeled;
        }

        BigDecimal maxCurrency = null;
        Matcher m = CURRENCY_PRICE.matcher(fullText);
        while (m.find()) {
            BigDecimal val = parseAmount(m.group(1));
            if (val != null && (maxCurrency == null || val.compareTo(maxCurrency) > 0)) {
                maxCurrency = val;
            }
        }
        if (maxCurrency != null) {
            return maxCurrency;
        }

        Matcher dashPrice = SLASH_DASH_PRICE.matcher(fullText);
        while (dashPrice.find()) {
            BigDecimal val = parseAmount(dashPrice.group(1));
            if (val != null && (maxCurrency == null || val.compareTo(maxCurrency) > 0)) {
                maxCurrency = val;
            }
        }
        return maxCurrency;
    }

    private static BigDecimal parseAmount(String raw) {
        try {
            BigDecimal val = new BigDecimal(raw.replace(",", ""));
            if (val.signum() < 0 || val.compareTo(new BigDecimal("10000000")) >= 0) {
                return null; // Reject phone/IMEI-like 8+ digit numbers
            }
            return val;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Integer extractWarrantyMonths(String text) {
        Matcher my = WARRANTY_YEARS.matcher(text);
        if (my.find()) {
            String g = my.group(1) != null ? my.group(1) : my.group(2);
            return Math.min(Integer.parseInt(g) * 12, 600);
        }
        Matcher wy = WARRANTY_WORD_YEARS.matcher(text);
        if (wy.find()) {
            int years = switch (wy.group(1).toLowerCase(Locale.ROOT)) {
                case "one" -> 1;
                case "two" -> 2;
                case "three" -> 3;
                case "four" -> 4;
                case "five" -> 5;
                default -> 0;
            };
            if (years > 0) return years * 12;
        }
        Matcher mm = WARRANTY_MONTHS.matcher(text);
        if (mm.find()) {
            String g = mm.group(1) != null ? mm.group(1) : mm.group(2);
            return Math.min(Integer.parseInt(g), 600);
        }
        return null;
    }

    private static boolean containsAny(String text, String... terms) {
        for (String t : terms) {
            if (text.contains(t)) return true;
        }
        return false;
    }

    private static boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}
