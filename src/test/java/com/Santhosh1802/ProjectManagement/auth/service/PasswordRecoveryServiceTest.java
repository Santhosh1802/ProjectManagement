package com.Santhosh1802.ProjectManagement.auth.service;

import com.Santhosh1802.ProjectManagement.auth.dto.request.ForgotPasswordRequest;
import com.Santhosh1802.ProjectManagement.auth.dto.request.ResetPasswordRequest;
import com.Santhosh1802.ProjectManagement.auth.entity.PasswordResetToken;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.auth.exception.InvalidTokenException;
import com.Santhosh1802.ProjectManagement.auth.exception.RateLimitExceededException;
import com.Santhosh1802.ProjectManagement.auth.exception.UserPasswordInvalidException;
import com.Santhosh1802.ProjectManagement.auth.repository.PasswordResetTokenRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.platform.security.TokenSecurityUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PasswordRecoveryServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;

    @Mock
    private EmailService emailService;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private PasswordRecoveryService passwordRecoveryService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(UUID.randomUUID());
        testUser.setEmail("developer@example.com");
        testUser.setFirstName("Dev");
        testUser.setPassword("OldHashPassword123!");
        testUser.setIsActive(true);
    }

    @Test
    void initiatePasswordReset_shouldReturnGenericMessage_whenUserDoesNotExist() {
        ForgotPasswordRequest request = new ForgotPasswordRequest("nonexistent@example.com");
        when(userRepository.findByEmail(request.getEmail())).thenReturn(Optional.empty());

        String message = passwordRecoveryService.initiatePasswordReset(request);

        assertEquals("If an account with that email exists, a password reset link has been sent.", message);
        verify(emailService, never()).sendPasswordResetEmail(any(), any(), any());
        verify(passwordResetTokenRepository, never()).save(any());
    }

    @Test
    void initiatePasswordReset_shouldSaveHashedTokenAndSendEmail_whenUserExists() {
        ForgotPasswordRequest request = new ForgotPasswordRequest("developer@example.com");
        when(userRepository.findByEmail("developer@example.com")).thenReturn(Optional.of(testUser));
        when(passwordResetTokenRepository.countByUserAndCreatedAtAfter(eq(testUser), any(Instant.class))).thenReturn(0L);

        String message = passwordRecoveryService.initiatePasswordReset(request);

        assertEquals("If an account with that email exists, a password reset link has been sent.", message);

        // Verify that raw token was passed to email service but SHA-256 hash was saved to repository
        ArgumentCaptor<String> rawTokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendPasswordResetEmail(eq("developer@example.com"), eq("Dev"), rawTokenCaptor.capture());

        String capturedRawToken = rawTokenCaptor.getValue();
        assertNotNull(capturedRawToken);
        assertFalse(capturedRawToken.isBlank());

        ArgumentCaptor<PasswordResetToken> tokenEntityCaptor = ArgumentCaptor.forClass(PasswordResetToken.class);
        verify(passwordResetTokenRepository).save(tokenEntityCaptor.capture());

        PasswordResetToken savedToken = tokenEntityCaptor.getValue();
        assertEquals(TokenSecurityUtil.hashToken(capturedRawToken), savedToken.getTokenHash());
        assertNotEquals(capturedRawToken, savedToken.getTokenHash());
        assertFalse(savedToken.isUsed());
        assertTrue(savedToken.getExpiresAt().isAfter(Instant.now()));
    }

    @Test
    void initiatePasswordReset_shouldThrowRateLimitExceededException_whenLimitReached() {
        ForgotPasswordRequest request = new ForgotPasswordRequest("developer@example.com");
        when(userRepository.findByEmail("developer@example.com")).thenReturn(Optional.of(testUser));
        when(passwordResetTokenRepository.countByUserAndCreatedAtAfter(eq(testUser), any(Instant.class))).thenReturn(5L);

        assertThrows(RateLimitExceededException.class, () -> passwordRecoveryService.initiatePasswordReset(request));
        verify(emailService, never()).sendPasswordResetEmail(any(), any(), any());
    }

    @Test
    void resetPassword_shouldSucceedAndUpdatePassword_whenTokenIsValid() {
        String rawToken = "my-secure-sample-token-1234567890123456";
        String tokenHash = TokenSecurityUtil.hashToken(rawToken);

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(testUser);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));
        token.setUsed(false);

        when(passwordResetTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(token));
        when(passwordEncoder.encode("NewPassword@2026")).thenReturn("encoded-new-password");

        ResetPasswordRequest request = new ResetPasswordRequest(rawToken, "NewPassword@2026");
        passwordRecoveryService.resetPassword(request);

        assertEquals("encoded-new-password", testUser.getPassword());
        assertTrue(token.isUsed());
        verify(userRepository).save(testUser);
        verify(passwordResetTokenRepository).save(token);
        verify(passwordResetTokenRepository).invalidateAllActiveTokensForUser(testUser);
    }

    @Test
    void resetPassword_shouldThrowInvalidTokenException_whenTokenIsExpired() {
        String rawToken = "expired-token-sample";
        String tokenHash = TokenSecurityUtil.hashToken(rawToken);

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(testUser);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(Instant.now().minus(5, ChronoUnit.MINUTES)); // Expired in the past
        token.setUsed(false);

        when(passwordResetTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(token));

        ResetPasswordRequest request = new ResetPasswordRequest(rawToken, "NewPassword@2026");
        assertThrows(InvalidTokenException.class, () -> passwordRecoveryService.resetPassword(request));

        verify(userRepository, never()).save(any());
    }

    @Test
    void resetPassword_shouldThrowInvalidTokenException_whenTokenAlreadyUsed() {
        String rawToken = "already-used-token";
        String tokenHash = TokenSecurityUtil.hashToken(rawToken);

        PasswordResetToken token = new PasswordResetToken();
        token.setUser(testUser);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(Instant.now().plus(10, ChronoUnit.MINUTES));
        token.setUsed(true); // Already consumed

        when(passwordResetTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(token));

        ResetPasswordRequest request = new ResetPasswordRequest(rawToken, "NewPassword@2026");
        assertThrows(InvalidTokenException.class, () -> passwordRecoveryService.resetPassword(request));

        verify(userRepository, never()).save(any());
    }

    @Test
    void resetPassword_shouldThrowUserPasswordInvalidException_whenPasswordTooShortOrWeak() {
        ResetPasswordRequest request = new ResetPasswordRequest("token-value", "short");

        assertThrows(UserPasswordInvalidException.class, () -> passwordRecoveryService.resetPassword(request));
        verify(passwordResetTokenRepository, never()).findByTokenHash(any());
    }
}
