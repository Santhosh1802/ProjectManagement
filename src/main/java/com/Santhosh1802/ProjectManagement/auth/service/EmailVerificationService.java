package com.Santhosh1802.ProjectManagement.auth.service;

import com.Santhosh1802.ProjectManagement.auth.dto.request.ResendVerificationRequest;
import com.Santhosh1802.ProjectManagement.auth.dto.request.VerifyEmailRequest;
import com.Santhosh1802.ProjectManagement.auth.dto.request.VerifyOtpRequest;
import com.Santhosh1802.ProjectManagement.auth.entity.EmailVerificationToken;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.auth.exception.InvalidTokenException;
import com.Santhosh1802.ProjectManagement.auth.exception.RateLimitExceededException;
import com.Santhosh1802.ProjectManagement.auth.repository.EmailVerificationTokenRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.platform.security.TokenSecurityUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class EmailVerificationService {

    private static final Logger log = LoggerFactory.getLogger(EmailVerificationService.class);
    private static final String GENERIC_RESEND_MESSAGE =
            "If an unverified account with that email exists, a verification link has been sent.";
    private static final int MAX_REQUESTS_PER_HOUR = 5;
    private static final Duration TOKEN_EXPIRY_DURATION = Duration.ofHours(24);
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository emailVerificationTokenRepository;
    private final EmailService emailService;

    public EmailVerificationService(
            UserRepository userRepository,
            EmailVerificationTokenRepository emailVerificationTokenRepository,
            EmailService emailService
    ) {
        this.userRepository = userRepository;
        this.emailVerificationTokenRepository = emailVerificationTokenRepository;
        this.emailService = emailService;
    }

    @Transactional
    public void sendVerificationEmailForUser(User user) {
        if (user == null || Boolean.TRUE.equals(user.getEmailVerified())) {
            return;
        }

        emailVerificationTokenRepository.invalidateAllActiveTokensForUser(user);

        String rawToken = TokenSecurityUtil.generateSecureToken();
        String tokenHash = TokenSecurityUtil.hashToken(rawToken);
        String otp = String.format("%06d", SECURE_RANDOM.nextInt(1_000_000));
        String otpHash = hashOtp(user.getEmail(), otp);

        EmailVerificationToken token = new EmailVerificationToken();
        token.setUser(user);
        token.setTokenHash(tokenHash);
        token.setOtpHash(otpHash);
        token.setExpiresAt(Instant.now().plus(TOKEN_EXPIRY_DURATION));
        token.setUsed(false);

        emailVerificationTokenRepository.save(token);

        emailService.sendVerificationEmail(user.getEmail(), user.getFirstName(), rawToken, otp);
        log.info("Email verification (link + OTP) dispatched for user id: {}", user.getId());
    }

    @Transactional
    public void verifyEmailWithOtp(VerifyOtpRequest request) {
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        User user = userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired verification code."));

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            return;
        }

        String otpHash = hashOtp(normalizedEmail, request.getOtp().trim());
        EmailVerificationToken token = emailVerificationTokenRepository.findByUserAndOtpHash(user, otpHash)
                .orElseThrow(() -> new InvalidTokenException("Invalid or expired verification code."));

        if (!token.isValid()) {
            throw new InvalidTokenException("Verification code has expired. Please request a new code.");
        }

        user.setEmailVerified(true);
        userRepository.save(user);

        token.setUsed(true);
        emailVerificationTokenRepository.save(token);
        emailVerificationTokenRepository.invalidateAllActiveTokensForUser(user);

        log.info("Email verified via OTP for user id: {}", user.getId());
    }

    private String hashOtp(String email, String otp) {
        return TokenSecurityUtil.hashToken(email.trim().toLowerCase() + ":" + otp.trim());
    }

    @Transactional
    public void verifyEmail(VerifyEmailRequest request) {
        String tokenHash = TokenSecurityUtil.hashToken(request.getToken().trim());
        EmailVerificationToken token = emailVerificationTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidTokenException("Email verification link is invalid or has expired."));

        if (!token.isValid()) {
            throw new InvalidTokenException("Email verification link is invalid or has expired.");
        }

        User user = token.getUser();
        user.setEmailVerified(true);
        userRepository.save(user);

        token.setUsed(true);
        emailVerificationTokenRepository.save(token);

        // Invalidate any remaining verification tokens
        emailVerificationTokenRepository.invalidateAllActiveTokensForUser(user);

        log.info("Email verified successfully for user id: {}", user.getId());
    }

    @Transactional
    public String resendVerification(ResendVerificationRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isEmpty() || !Boolean.TRUE.equals(userOptional.get().getIsActive())) {
            TokenSecurityUtil.dummyHashDelay();
            return GENERIC_RESEND_MESSAGE;
        }

        User user = userOptional.get();

        if (Boolean.TRUE.equals(user.getEmailVerified())) {
            TokenSecurityUtil.dummyHashDelay();
            return GENERIC_RESEND_MESSAGE;
        }

        Instant oneHourAgo = Instant.now().minus(Duration.ofHours(1));
        long recentRequests = emailVerificationTokenRepository.countByUserAndCreatedAtAfter(user, oneHourAgo);
        if (recentRequests >= MAX_REQUESTS_PER_HOUR) {
            log.warn("Rate limit exceeded for email verification resend requests for user id: {}", user.getId());
            throw new RateLimitExceededException("Too many verification requests. Please try again later.");
        }

        sendVerificationEmailForUser(user);
        return GENERIC_RESEND_MESSAGE;
    }
}
