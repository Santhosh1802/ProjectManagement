package com.Santhosh1802.ProjectManagement.auth.service;

import com.Santhosh1802.ProjectManagement.auth.dto.request.LoginUserRequest;
import com.Santhosh1802.ProjectManagement.auth.dto.request.RegisterUserRequest;
import com.Santhosh1802.ProjectManagement.auth.dto.response.RegisterUserResponse;
import com.Santhosh1802.ProjectManagement.users.dto.response.GetUserResponse;
import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.auth.exception.InvalidTokenException;
import com.Santhosh1802.ProjectManagement.users.exception.UserAlreadyExistException;
import com.Santhosh1802.ProjectManagement.auth.exception.UserNotAuthenticatedException;
import com.Santhosh1802.ProjectManagement.users.exception.UserNotFoundException;
import com.Santhosh1802.ProjectManagement.auth.exception.UserPasswordInvalidException;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.platform.security.TotpUtil;
import com.Santhosh1802.ProjectManagement.users.entity.UserRole;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Map;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private EmailVerificationService emailVerificationService;

    private GetUserResponse returnGetUserResponse(User user) {
        return new GetUserResponse(
                user.getId(),
                user.getFirstName(),
                user.getLastName(),
                user.getEmail(),
                user.getUserRole(),
                user.getIsActive(),
                user.getEmailVerified(),
                user.getCreatedAt(),
                user.getUpdatedAt(),
                user.getLastLoginAt(),
                user.getAvatarUrl(),
                Boolean.TRUE.equals(user.getMfaEnabled())
        );
    }

    @Transactional
    public RegisterUserResponse registerUser(RegisterUserRequest registerUserRequest) {
        boolean userExist = userRepository.findByEmail(registerUserRequest.getEmail()).isPresent();
        if (!userExist) {
            User user = new User();
            user.setFirstName(registerUserRequest.getFirstName());
            user.setLastName(registerUserRequest.getLastName());
            user.setEmail(registerUserRequest.getEmail());
            user.setPassword(passwordEncoder.encode(registerUserRequest.getPassword()));

            user.setUserRole(UserRole.USER);
            user.setIsActive(true);
            user.setEmailVerified(false);
            user.setMfaEnabled(false);

            User createdUser = userRepository.save(user);

            emailVerificationService.sendVerificationEmailForUser(createdUser);

            return new RegisterUserResponse(
                    createdUser.getId(),
                    createdUser.getFirstName(),
                    createdUser.getLastName(),
                    createdUser.getEmail(),
                    createdUser.getUserRole(),
                    createdUser.getIsActive(),
                    createdUser.getEmailVerified(),
                    createdUser.getCreatedAt(),
                    createdUser.getUpdatedAt(),
                    createdUser.getLastLoginAt(),
                    createdUser.getAvatarUrl(),
                    Boolean.TRUE.equals(createdUser.getMfaEnabled())
            );
        } else {
            throw new UserAlreadyExistException("Email already exists");
        }
    }

    @Transactional
    public GetUserResponse updateLoginDetails(LoginUserRequest loginUserRequest) {
        User user = userRepository.findByEmail(loginUserRequest.getEmail())
                .orElseThrow(() -> new UserNotFoundException("User with email: " + loginUserRequest.getEmail() + " not found"));
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);
        return returnGetUserResponse(user);
    }

    public GetUserResponse getAuthenticatedUser(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User with email: " + email + " not found"));

        if (Boolean.FALSE.equals(user.getIsActive())) {
            throw new UserNotAuthenticatedException("User account is deactivated");
        }

        return returnGetUserResponse(user);
    }

    public boolean isMfaEnabledForEmail(String email) {
        return userRepository.findByEmail(email)
                .map(u -> Boolean.TRUE.equals(u.getMfaEnabled()) && u.getMfaSecret() != null && !u.getMfaSecret().isBlank())
                .orElse(false);
    }

    public void verifyMfaForLogin(String email, String code) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User with email: " + email + " not found"));
        if (!Boolean.TRUE.equals(user.getMfaEnabled()) || user.getMfaSecret() == null) {
            return;
        }
        if (!TotpUtil.verifyCode(user.getMfaSecret(), code)) {
            throw new InvalidTokenException("Invalid 6-digit MFA code. Please check your authenticator app.");
        }
    }

    @Transactional
    public Map<String, Object> initiateMfaSetup(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User with email: " + email + " not found"));
        String secret = TotpUtil.generateSecret();
        user.setMfaSecret(secret);
        userRepository.save(user);

        String otpAuthUri = TotpUtil.buildOtpAuthUri(user.getEmail(), secret);
        return Map.of(
                "secret", secret,
                "otpAuthUri", otpAuthUri,
                "mfaEnabled", Boolean.TRUE.equals(user.getMfaEnabled())
        );
    }

    @Transactional
    public GetUserResponse enableMfa(String email, String code) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User with email: " + email + " not found"));
        if (user.getMfaSecret() == null || user.getMfaSecret().isBlank()) {
            throw new InvalidTokenException("MFA setup has not been initialized. Please generate a secret first.");
        }
        if (!TotpUtil.verifyCode(user.getMfaSecret(), code)) {
            throw new InvalidTokenException("Invalid 6-digit verification code. Please try again.");
        }
        user.setMfaEnabled(true);
        User saved = userRepository.save(user);
        return returnGetUserResponse(saved);
    }

    @Transactional
    public GetUserResponse disableMfa(String email, String password) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException("User with email: " + email + " not found"));
        if (password == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new UserPasswordInvalidException("Current password is incorrect.");
        }
        user.setMfaEnabled(false);
        user.setMfaSecret(null);
        User saved = userRepository.save(user);
        return returnGetUserResponse(saved);
    }
}
