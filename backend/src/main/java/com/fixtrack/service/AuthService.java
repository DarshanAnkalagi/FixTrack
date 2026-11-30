package com.fixtrack.service;

import com.fixtrack.dto.Dtos.AuthResponse;
import com.fixtrack.dto.Dtos.ChangePasswordRequest;
import com.fixtrack.dto.Dtos.EmailRequest;
import com.fixtrack.dto.Dtos.LoginRequest;
import com.fixtrack.dto.Dtos.RegisterRequest;
import com.fixtrack.dto.Dtos.ResetPasswordRequest;
import com.fixtrack.dto.Dtos.ResetSessionResponse;
import com.fixtrack.dto.Dtos.SecurityQuestionResponse;
import com.fixtrack.dto.Dtos.VerifySecurityAnswerRequest;

public interface AuthService {
    AuthResponse register(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    SecurityQuestionResponse getSecurityQuestion(EmailRequest request);
    ResetSessionResponse verifySecurityAnswer(VerifySecurityAnswerRequest request);
    void resetPassword(ResetPasswordRequest request);
    void changePassword(String email, ChangePasswordRequest request);
}
