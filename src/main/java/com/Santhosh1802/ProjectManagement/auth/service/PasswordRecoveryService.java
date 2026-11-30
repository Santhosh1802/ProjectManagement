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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

@Service
public class PasswordRecoveryService {

    private static final Logger log = LoggerFactory.getLogger(PasswordRecoveryService.class);
    private static final String GENERIC_RESET_MESSAGE =
            "If an account with that email exists, a password reset link has been sent.";
    private static final int MAX_REQUESTS_PER_HOUR = 5;
    private static final Duration TOKEN_EXPIRY_DURATION = Duration.ofMinutes(15);

    private final UserRepository userRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    public PasswordRecoveryService(
            UserRepository userRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            EmailService emailService,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public String initiatePasswordReset(ForgotPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        Optional<User> userOptional = userRepository.findByEmail(email);

        if (userOptional.isEmpty() || !Boolean.TRUE.equals(userOptional.get().getIsActive())) {
            // Mitigate timing attacks by executing a constant-time hashing dummy delay
            TokenSecurityUtil.dummyHashDelay();
            log.debug("Password reset requested for non-existent or inactive email.");
            return GENERIC_RESET_MESSAGE;
        }

        User user = userOptional.get();

        // Rate limiting: at most 5 reset tokens in the last hour
        Instant oneHourAgo = Instant.now().minus(Duration.ofHours(1));
        long recentRequests = passwordResetTokenRepository.countByUserAndCreatedAtAfter(user, oneHourAgo);
        if (recentRequests >= MAX_REQUESTS_PER_HOUR) {
            log.warn("Rate limit exceeded for password reset requests for user id: {}", user.getId());
            throw new RateLimitExceededException("Too many password reset requests. Please try again later.");
        }

        // Invalidate previously active tokens for this user before issuing a new one
        passwordResetTokenRepository.invalidateAllActiveTokensForUser(user);

        // Generate high-entropy 32-byte token
        String rawToken = TokenSecurityUtil.generateSecureToken();
        String tokenHash = TokenSecurityUtil.hashToken(rawToken);

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUser(user);
        resetToken.setTokenHash(tokenHash);
        resetToken.setExpiresAt(Instant.now().plus(TOKEN_EXPIRY_DURATION));
        resetToken.setUsed(false);

        passwordResetTokenRepository.save(resetToken);

        // Dispatch email with raw token
        emailService.sendPasswordResetEmail(user.getEmail(), user.getFirstName(), rawToken);

        log.info("Password reset initiated for user id: {}", user.getId());
        return GENERIC_RESET_MESSAGE;
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        validatePasswordComplexity(request.getNewPassword());

        String tokenHash = TokenSecurityUtil.hashToken(request.getToken().trim());
        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(tokenHash)
                .orElseThrow(() -> new InvalidTokenException("Password reset link is invalid or has expired."));

        if (!token.isValid()) {
            throw new InvalidTokenException("Password reset link is invalid or has expired.");
        }

        User user = token.getUser();
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);

        // Consume the token atomically
        token.setUsed(true);
        passwordResetTokenRepository.save(token);

        // Invalidate any other active reset tokens for this user
        passwordResetTokenRepository.invalidateAllActiveTokensForUser(user);

        log.info("Password successfully reset for user id: {}", user.getId());
    }

    private void validatePasswordComplexity(String password) {
        if (password == null || password.length() < 8) {
            throw new UserPasswordInvalidException("Password must be at least 8 characters long.");
        }
        boolean hasUpper = false;
        boolean hasLower = false;
        boolean hasDigitOrSpecial = false;

        for (char c : password.toCharArray()) {
            if (Character.isUpperCase(c)) hasUpper = true;
            else if (Character.isLowerCase(c)) hasLower = true;
            else hasDigitOrSpecial = true;
        }

        if (!hasUpper || !hasLower || !hasDigitOrSpecial) {
            throw new UserPasswordInvalidException(
                    "Password must contain at least one uppercase letter, one lowercase letter, and one number or special character."
            );
        }
    }
}
