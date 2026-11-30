package com.fixtrack.entity;

import com.fixtrack.enumeration.OtpPurpose;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * One-time verification token for email verification and password reset flows.
 * Stores a BCrypt hash of the 6-digit OTP and enforces expiry and attempt limits.
 */
@Entity
@Table(name = "otp_tokens")
public class OtpToken extends BaseEntity {

    public static final int MAX_ATTEMPTS = 5;

    @Column(nullable = false)
    private String email;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private OtpPurpose purpose;

    @Column(name = "otp_hash", nullable = false)
    private String otpHash;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(nullable = false)
    private Integer attempts = 0;

    @Column(nullable = false)
    private Boolean used = Boolean.FALSE;

    public OtpToken() {
        super();
    }

    public OtpToken(String email, OtpPurpose purpose, String otpHash, LocalDateTime expiresAt) {
        super();
        setEmail(email);
        setPurpose(purpose);
        setOtpHash(otpHash);
        setExpiresAt(expiresAt);
        this.attempts = 0;
        this.used = Boolean.FALSE;
    }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email == null ? null : email.trim().toLowerCase(); }

    public OtpPurpose getPurpose() { return purpose; }
    public void setPurpose(OtpPurpose purpose) { this.purpose = purpose; }

    public String getOtpHash() { return otpHash; }
    public void setOtpHash(String otpHash) { this.otpHash = otpHash; }

    public LocalDateTime getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDateTime expiresAt) { this.expiresAt = expiresAt; }

    public Integer getAttempts() { return attempts; }
    public void setAttempts(Integer attempts) { this.attempts = attempts == null ? 0 : attempts; }

    public Boolean getUsed() { return used; }
    public void setUsed(Boolean used) { this.used = used == null ? Boolean.FALSE : used; }

    public boolean isExpired(LocalDateTime now) {
        return expiresAt.isBefore(now);
    }

    public boolean isLocked() {
        return attempts >= MAX_ATTEMPTS;
    }

    public void incrementAttempts() {
        this.attempts = this.attempts + 1;
    }
}
