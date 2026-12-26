package com.fixtrack.service;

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
import com.fixtrack.enumeration.SecurityQuestion;
import com.fixtrack.exception.FixTrackException;
import com.fixtrack.repository.OtpTokenRepository;
import com.fixtrack.repository.UserRepository;
import com.fixtrack.service.impl.AuthServiceImpl;
import com.fixtrack.util.ActivityLog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.time.LocalDateTime;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private OtpTokenRepository resetTokenRepository;

    private PasswordEncoder encoder;
    private JwtService jwtService;
    private AuthServiceImpl authService;

    @BeforeEach
    void setUp() {
        encoder = new BCryptPasswordEncoder();
        jwtService = new JwtService("Zml4dHJhY2stc2VjcmV0LWtleS1jaGFuZ2UtbWUtaW4tcHJvZHVjdGlvbi0xMjM0NTY=", 86400000L);
        authService = new AuthServiceImpl(userRepository, resetTokenRepository, encoder, jwtService, new ActivityLog(), 10);
    }

    @Test
    void registerAndLoginWithHashedSecurityAnswer() {
        when(userRepository.existsByEmail("darshan@example.com")).thenReturn(false);

        AuthResponse reg = authService.register(new RegisterRequest(
                "Darshan", "darshan@example.com", "Strong@123",
                SecurityQuestion.FIRST_SCHOOL, "National Public School"));
        assertNotNull(reg.token());

        ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(captor.capture());
        User saved = captor.getValue();
        assertEquals(SecurityQuestion.FIRST_SCHOOL, saved.getSecurityQuestion());
        assertTrue(encoder.matches("national public school", saved.getSecurityAnswerHash()));

        when(userRepository.findByEmail("darshan@example.com")).thenReturn(Optional.of(saved));
        AuthResponse login = authService.login(new LoginRequest("darshan@example.com", "Strong@123"));
        assertEquals("darshan@example.com", login.email());
    }

    @Test
    void forgotPasswordRequiresVerifiedSecurityAnswerBeforeReset() {
        User user = new User("Darshan", "darshan@example.com",
                encoder.encode("OldPass@123"),
                SecurityQuestion.BIRTH_CITY,
                encoder.encode("bengaluru"));
        when(userRepository.findByEmail("darshan@example.com")).thenReturn(Optional.of(user));

        SecurityQuestionResponse q = authService.getSecurityQuestion(new EmailRequest("darshan@example.com"));
        assertEquals("In which city were you born?", q.question());

        assertThrows(FixTrackException.class, () ->
                authService.verifySecurityAnswer(new VerifySecurityAnswerRequest("darshan@example.com", "wrong")));

        ResetSessionResponse session = authService.verifySecurityAnswer(
                new VerifySecurityAnswerRequest("darshan@example.com", "  Bengaluru  "));
        assertNotNull(session.resetToken());
        verify(resetTokenRepository).save(any(OtpToken.class));

        OtpToken storedToken = new OtpToken("darshan@example.com", OtpPurpose.PASSWORD_RESET_VERIFIED,
                encoder.encode(session.resetToken()), LocalDateTime.now().plusMinutes(10));
        when(resetTokenRepository.findTopByEmailAndPurposeAndUsedFalseOrderByIdDesc(
                "darshan@example.com", OtpPurpose.PASSWORD_RESET_VERIFIED))
                .thenReturn(Optional.of(storedToken));

        authService.resetPassword(new ResetPasswordRequest(
                "darshan@example.com", session.resetToken(), "NewStrong@456"));

        assertTrue(encoder.matches("NewStrong@456", user.getPasswordHash()));
        assertTrue(storedToken.getUsed());
    }

    @Test
    void changePasswordVerifiesCurrentPassword() {
        User user = new User("Darshan", "darshan@example.com",
                encoder.encode("Current@123"),
                SecurityQuestion.FIRST_PHONE,
                encoder.encode("nokia"));
        when(userRepository.findByEmail("darshan@example.com")).thenReturn(Optional.of(user));

        assertThrows(FixTrackException.class, () ->
                authService.changePassword("darshan@example.com",
                        new ChangePasswordRequest("Wrong@123", "BrandNew@999")));

        authService.changePassword("darshan@example.com",
                new ChangePasswordRequest("Current@123", "BrandNew@999"));
        assertTrue(encoder.matches("BrandNew@999", user.getPasswordHash()));
    }

    @Test
    void blocksRegistrationWhenMaxUsersReached() {
        AuthServiceImpl capped = new AuthServiceImpl(
                userRepository, resetTokenRepository, encoder, jwtService, new ActivityLog(), 10, 100L);
        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(userRepository.count()).thenReturn(100L);

        FixTrackException ex = assertThrows(FixTrackException.class, () -> capped.register(
                new RegisterRequest("New User", "new@example.com", "Strong@123",
                        SecurityQuestion.BIRTH_CITY, "Mysuru")));
        assertEquals(403, ex.getStatus().value());
        verify(userRepository, never()).save(any());
    }
}
