package com.fixtrack.entity;

import com.fixtrack.enumeration.SecurityQuestion;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;

/**
 * Application user account entity. Inherits id and timestamps from BaseEntity.
 * Stores BCrypt-hashed password and BCrypt-hashed security answer for zero-SMTP password recovery.
 */
@Entity
@Table(name = "users")
public class User extends BaseEntity {

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "security_question", nullable = false)
    private SecurityQuestion securityQuestion;

    @Column(name = "security_answer_hash", nullable = false)
    private String securityAnswerHash;

    public User() {
        super();
    }

    public User(String name, String email, String passwordHash,
                SecurityQuestion securityQuestion, String securityAnswerHash) {
        this();
        setName(name);
        setEmail(email);
        setPasswordHash(passwordHash);
        setSecurityQuestion(securityQuestion);
        setSecurityAnswerHash(securityAnswerHash);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("User name cannot be blank");
        }
        this.name = name.trim();
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new IllegalArgumentException("User email cannot be blank");
        }
        this.email = email.trim().toLowerCase();
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        if (passwordHash == null || passwordHash.isBlank()) {
            throw new IllegalArgumentException("Password hash cannot be blank");
        }
        this.passwordHash = passwordHash;
    }

    public SecurityQuestion getSecurityQuestion() {
        return securityQuestion;
    }

    public void setSecurityQuestion(SecurityQuestion securityQuestion) {
        this.securityQuestion = securityQuestion == null ? SecurityQuestion.FIRST_SCHOOL : securityQuestion;
    }

    public String getSecurityAnswerHash() {
        return securityAnswerHash;
    }

    public void setSecurityAnswerHash(String securityAnswerHash) {
        if (securityAnswerHash == null || securityAnswerHash.isBlank()) {
            throw new IllegalArgumentException("Security answer hash cannot be blank");
        }
        this.securityAnswerHash = securityAnswerHash;
    }

    @Override
    public String toString() {
        return "User{id=" + getId() + ", name='" + name + "', email='" + email + "'}";
    }
}
