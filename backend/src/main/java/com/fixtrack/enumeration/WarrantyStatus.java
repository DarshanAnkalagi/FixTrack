package com.fixtrack.enumeration;

/**
 * Computed warranty state for a product (never stored in the database).
 */
public enum WarrantyStatus {
    ACTIVE("Active"),
    EXPIRING_SOON("Expiring soon"),
    EXPIRED("Expired");

    private final String displayLabel;

    WarrantyStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
