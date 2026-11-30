package com.fixtrack.controller;

import com.fixtrack.dto.ApiResponse;
import com.fixtrack.dto.Dtos.AuthResponse;
import com.fixtrack.dto.Dtos.ChangePasswordRequest;
import com.fixtrack.dto.Dtos.EmailRequest;
import com.fixtrack.dto.Dtos.LoginRequest;
import com.fixtrack.dto.Dtos.RegisterRequest;
import com.fixtrack.dto.Dtos.ResetPasswordRequest;
import com.fixtrack.dto.Dtos.ResetSessionResponse;
import com.fixtrack.dto.Dtos.SecurityQuestionResponse;
import com.fixtrack.dto.Dtos.VerifySecurityAnswerRequest;
import com.fixtrack.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ApiResponse.ok("Account registered", authService.register(request));
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ApiResponse.ok("Login successful", authService.login(request));
    }

    @PostMapping("/forgot-password/question")
    public ApiResponse<SecurityQuestionResponse> securityQuestion(@Valid @RequestBody EmailRequest request) {
        return ApiResponse.ok(authService.getSecurityQuestion(request));
    }

    @PostMapping("/forgot-password/verify")
    public ApiResponse<ResetSessionResponse> verifySecurityAnswer(
            @Valid @RequestBody VerifySecurityAnswerRequest request) {
        return ApiResponse.ok("Security answer verified. You may now set a new password.",
                authService.verifySecurityAnswer(request));
    }

    @PostMapping("/reset-password")
    public ApiResponse<Void> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return ApiResponse.ok("Password reset successful. Please sign in.", null);
    }

    @PostMapping("/change-password")
    public ApiResponse<Void> changePassword(Authentication auth,
                                            @Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(auth.getName(), request);
        return ApiResponse.ok("Password changed successfully.", null);
    }
}
