package com.fixtrack.enumeration;

/**
 * Purpose of a short-lived verified password-reset token.
 */
public enum OtpPurpose {
    PASSWORD_RESET_VERIFIED("Verified Password Reset Session");

    private final String displayLabel;

    OtpPurpose(String displayLabel) {
        this.displayLabel = displayLabel;
    }

    public String getDisplayLabel() {
        return displayLabel;
    }
}
