package com.fixtrack.enumeration;

/**
 * Lifecycle status of a product repair record.
 */
public enum RepairStatus {
    REPORTED("Reported"),
    IN_PROGRESS("In progress"),
    COMPLETED("Completed");

    private final String displayLabel;

    RepairStatus(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
