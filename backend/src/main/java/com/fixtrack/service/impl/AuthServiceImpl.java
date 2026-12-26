package com.fixtrack.service.impl;

import com.fixtrack.config.JwtService;
import com.fixtrack.dto.Dtos.AuthResponse;
import com.fixtrack.dto.Dtos.ChangePasswordRequest;
import com.fixtrack.dto.Dtos.EmailRequest;
import com.fixtrack.dto.Dtos.LoginRequest;
import com.fixtrack.dto.Dtos.RegisterRequest;
import com.fixtrack.dto.Dtos.ResetPasswordRequest;
import com.fixtrack.dto.Dtos.ResetSessionResponse;
import com.fixtrack.dto.Dtos.SecurityQuestionResponse;
import com.fixtrack.dto.Dtos.VerifySecurityAnswerRequest;
import com.fixtrack.entity.OtpToken;
import com.fixtrack.entity.User;
import com.fixtrack.enumeration.OtpPurpose;
import com.fixtrack.exception.FixTrackException;
import com.fixtrack.repository.OtpTokenRepository;
import com.fixtrack.repository.UserRepository;
import com.fixtrack.service.AuthService;
import com.fixtrack.util.ActivityLog;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

@Service
public class AuthServiceImpl implements AuthService {

    private final UserRepository users;
    private final OtpTokenRepository resetTokens;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    private final ActivityLog activityLog;
    private final int resetExpiryMinutes;
    private final long maxUsers;

    public AuthServiceImpl(UserRepository users,
                           OtpTokenRepository resetTokens,
                           PasswordEncoder encoder,
                           JwtService jwt,
                           ActivityLog activityLog,
                           int resetExpiryMinutes) {
        this(users, resetTokens, encoder, jwt, activityLog, resetExpiryMinutes, 100L);
    }

    @Autowired
    public AuthServiceImpl(UserRepository users,
                           OtpTokenRepository resetTokens,
                           PasswordEncoder encoder,
                           JwtService jwt,
                           ActivityLog activityLog,
                           @Value("${app.reset.expiration-minutes:10}") int resetExpiryMinutes,
                           @Value("${app.limits.max-users:100}") long maxUsers) {
        this.users = users;
        this.resetTokens = resetTokens;
        this.encoder = encoder;
        this.jwt = jwt;
        this.activityLog = activityLog;
        this.resetExpiryMinutes = resetExpiryMinutes;
        this.maxUsers = maxUsers;
    }

    @Override
    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) {
            throw new FixTrackException(HttpStatus.CONFLICT, "Email already registered");
        }
        if (maxUsers > 0 && users.count() >= maxUsers) {
            throw new FixTrackException(HttpStatus.FORBIDDEN,
                    "Registration limit reached (" + maxUsers + " users). Please contact the administrator.");
        }
        String normalizedAnswer = normalizeAnswer(request.securityAnswer());
        User user = new User(
                request.name().trim(),
                email,
                encoder.encode(request.password()),
                request.securityQuestion(),
                encoder.encode(normalizedAnswer)
        );
        users.save(user);
        activityLog.record(email, "Account registered");
        return new AuthResponse(jwt.generate(email), user.getName(), email);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = users.findByEmail(email)
                .filter(u -> encoder.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new FixTrackException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        activityLog.record(email, "Logged in");
        return new AuthResponse(jwt.generate(email), user.getName(), email);
    }

    @Override
    @Transactional(readOnly = true)
    public SecurityQuestionResponse getSecurityQuestion(EmailRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = users.findByEmail(email)
                .orElseThrow(() -> new FixTrackException(HttpStatus.NOT_FOUND,
                        "No registered account found for this email"));
        return new SecurityQuestionResponse(email, user.getSecurityQuestion().getPrompt());
    }

    @Override
    @Transactional
    public ResetSessionResponse verifySecurityAnswer(VerifySecurityAnswerRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = users.findByEmail(email)
                .orElseThrow(() -> new FixTrackException(HttpStatus.NOT_FOUND,
                        "No registered account found for this email"));

        String normalized = normalizeAnswer(request.securityAnswer());
        if (!encoder.matches(normalized, user.getSecurityAnswerHash())) {
            throw new FixTrackException(HttpStatus.BAD_REQUEST, "Incorrect security answer");
        }

        resetTokens.deleteByEmailAndPurpose(email, OtpPurpose.PASSWORD_RESET_VERIFIED);
        String resetToken = UUID.randomUUID().toString();
        OtpToken session = new OtpToken(
                email,
                OtpPurpose.PASSWORD_RESET_VERIFIED,
                encoder.encode(resetToken),
                LocalDateTime.now().plusMinutes(resetExpiryMinutes)
        );
        resetTokens.save(session);
        activityLog.record(email, "Security question verified for password reset");
        return new ResetSessionResponse(email, resetToken);
    }

    @Override
    @Transactional(noRollbackFor = FixTrackException.class)
    public void resetPassword(ResetPasswordRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        User user = users.findByEmail(email)
                .orElseThrow(() -> new FixTrackException(HttpStatus.BAD_REQUEST, "Invalid reset request"));

        OtpToken token = resetTokens.findTopByEmailAndPurposeAndUsedFalseOrderByIdDesc(
                        email, OtpPurpose.PASSWORD_RESET_VERIFIED)
                .orElseThrow(() -> new FixTrackException(HttpStatus.BAD_REQUEST,
                        "Please verify your security answer first"));

        if (token.isExpired(LocalDateTime.now())) {
            throw new FixTrackException(HttpStatus.BAD_REQUEST,
                    "Reset session expired. Please verify your security answer again.");
        }
        if (token.isLocked()) {
            throw new FixTrackException(HttpStatus.BAD_REQUEST,
                    "Too many failed attempts. Please verify your security answer again.");
        }
        if (!encoder.matches(request.resetToken().trim(), token.getOtpHash())) {
            token.incrementAttempts();
            resetTokens.save(token);
            throw new FixTrackException(HttpStatus.BAD_REQUEST, "Invalid reset session token");
        }

        token.setUsed(Boolean.TRUE);
        resetTokens.save(token);
        user.setPasswordHash(encoder.encode(request.newPassword()));
        users.save(user);
        activityLog.record(email, "Password reset via security verification");
    }

    @Override
    @Transactional
    public void changePassword(String email, ChangePasswordRequest request) {
        User user = users.findByEmail(email)
                .orElseThrow(() -> new FixTrackException(HttpStatus.UNAUTHORIZED, "User not found"));
        if (!encoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new FixTrackException(HttpStatus.BAD_REQUEST, "Current password is incorrect");
        }
        if (encoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new FixTrackException(HttpStatus.BAD_REQUEST,
                    "New password must be different from your current password");
        }
        user.setPasswordHash(encoder.encode(request.newPassword()));
        users.save(user);
        activityLog.record(email, "Password changed");
    }

    private String normalizeAnswer(String raw) {
        return raw == null ? "" : raw.trim().toLowerCase(Locale.ROOT);
    }
}
