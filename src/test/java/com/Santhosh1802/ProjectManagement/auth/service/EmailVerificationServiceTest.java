package com.Santhosh1802.ProjectManagement.auth.service;

import com.Santhosh1802.ProjectManagement.auth.dto.request.ResendVerificationRequest;
import com.Santhosh1802.ProjectManagement.auth.dto.request.VerifyEmailRequest;
import com.Santhosh1802.ProjectManagement.auth.entity.EmailVerificationToken;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.auth.exception.InvalidTokenException;
import com.Santhosh1802.ProjectManagement.auth.exception.RateLimitExceededException;
import com.Santhosh1802.ProjectManagement.auth.repository.EmailVerificationTokenRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.platform.security.TokenSecurityUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailVerificationServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmailVerificationTokenRepository emailVerificationTokenRepository;

    @Mock
    private EmailService emailService;

    @InjectMocks
    private EmailVerificationService emailVerificationService;

    private User testUser;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setId(UUID.randomUUID());
        testUser.setEmail("developer@example.com");
        testUser.setFirstName("Dev");
        testUser.setIsActive(true);
        testUser.setEmailVerified(false);
    }

    @Test
    void sendVerificationEmailForUser_shouldGenerateTokenAndSendEmail() {
        emailVerificationService.sendVerificationEmailForUser(testUser);

        ArgumentCaptor<String> rawTokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(emailService).sendVerificationEmail(eq("developer@example.com"), eq("Dev"), rawTokenCaptor.capture());

        ArgumentCaptor<EmailVerificationToken> tokenCaptor = ArgumentCaptor.forClass(EmailVerificationToken.class);
        verify(emailVerificationTokenRepository).save(tokenCaptor.capture());

        EmailVerificationToken savedToken = tokenCaptor.getValue();
        assertEquals(TokenSecurityUtil.hashToken(rawTokenCaptor.getValue()), savedToken.getTokenHash());
        assertFalse(savedToken.isUsed());
    }

    @Test
    void verifyEmail_shouldMarkUserEmailVerifiedAndConsumeToken() {
        String rawToken = "raw-verification-token-sample";
        String tokenHash = TokenSecurityUtil.hashToken(rawToken);

        EmailVerificationToken token = new EmailVerificationToken();
        token.setUser(testUser);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(Instant.now().plus(24, ChronoUnit.HOURS));
        token.setUsed(false);

        when(emailVerificationTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(token));

        VerifyEmailRequest request = new VerifyEmailRequest(rawToken);
        emailVerificationService.verifyEmail(request);

        assertTrue(testUser.getEmailVerified());
        assertTrue(token.isUsed());
        verify(userRepository).save(testUser);
        verify(emailVerificationTokenRepository).save(token);
    }

    @Test
    void verifyEmail_shouldThrowInvalidTokenException_whenTokenExpired() {
        String rawToken = "expired-verification-token";
        String tokenHash = TokenSecurityUtil.hashToken(rawToken);

        EmailVerificationToken token = new EmailVerificationToken();
        token.setUser(testUser);
        token.setTokenHash(tokenHash);
        token.setExpiresAt(Instant.now().minus(1, ChronoUnit.HOURS));
        token.setUsed(false);

        when(emailVerificationTokenRepository.findByTokenHash(tokenHash)).thenReturn(Optional.of(token));

        VerifyEmailRequest request = new VerifyEmailRequest(rawToken);
        assertThrows(InvalidTokenException.class, () -> emailVerificationService.verifyEmail(request));
        assertFalse(testUser.getEmailVerified());
    }

    @Test
    void resendVerification_shouldReturnGenericMessage_whenAlreadyVerified() {
        testUser.setEmailVerified(true);
        when(userRepository.findByEmail("developer@example.com")).thenReturn(Optional.of(testUser));

        ResendVerificationRequest request = new ResendVerificationRequest("developer@example.com");
        String message = emailVerificationService.resendVerification(request);

        assertEquals("If an unverified account with that email exists, a verification link has been sent.", message);
        verify(emailService, never()).sendVerificationEmail(any(), any(), any());
    }

    @Test
    void resendVerification_shouldThrowRateLimitExceededException_whenExceeded() {
        when(userRepository.findByEmail("developer@example.com")).thenReturn(Optional.of(testUser));
        when(emailVerificationTokenRepository.countByUserAndCreatedAtAfter(eq(testUser), any(Instant.class))).thenReturn(5L);

        ResendVerificationRequest request = new ResendVerificationRequest("developer@example.com");
        assertThrows(RateLimitExceededException.class, () -> emailVerificationService.resendVerification(request));
    }
}
