package com.fixtrack.enumeration;

/**
 * Allowed product categories stored as STRING in PostgreSQL.
 */
public enum ProductCategory {
    ELECTRONICS("Electronics"),
    HOME_APPLIANCES("Home Appliances"),
    GADGETS("Gadgets"),
    FURNITURE("Furniture"),
    OTHER("Other");

    private final String displayLabel;

    ProductCategory(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
