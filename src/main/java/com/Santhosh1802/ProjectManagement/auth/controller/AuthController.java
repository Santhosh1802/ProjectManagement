package com.Santhosh1802.ProjectManagement.auth.controller;

import com.Santhosh1802.ProjectManagement.auth.dto.request.LoginUserRequest;
import com.Santhosh1802.ProjectManagement.auth.dto.request.RegisterUserRequest;
import com.Santhosh1802.ProjectManagement.auth.dto.response.RegisterUserResponse;
import com.Santhosh1802.ProjectManagement.users.dto.response.GetUserResponse;
import com.Santhosh1802.ProjectManagement.auth.exception.UserNotAuthenticatedException;
import com.Santhosh1802.ProjectManagement.auth.service.AuthService;
import com.Santhosh1802.ProjectManagement.platform.dto.ApiResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;


import java.time.LocalDateTime;

/**
 * REST controller responsible for authentication and session management.
 *
 * <p>
 * Provides endpoints for user registration, login, logout, authentication
 * status checks, and CSRF token retrieval.
 * </p>
 *
 * <p>
 * Authentication is handled using Spring Security with a session-based
 * security context. The controller does not directly manage passwords;
 * credential verification is delegated to Spring Security's
 * {@link AuthenticationManager}.
 * </p>
 *
 * @apiNote Base endpoint: {@code /api/auth}
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final AuthenticationManager authenticationManager;
    private final SecurityContextRepository securityContextRepository;
    private final com.Santhosh1802.ProjectManagement.auth.service.PasswordRecoveryService passwordRecoveryService;
    private final com.Santhosh1802.ProjectManagement.auth.service.EmailVerificationService emailVerificationService;
    private final com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService accessPolicyService;

    public AuthController(
            AuthService authService,
            AuthenticationManager authenticationManager,
            SecurityContextRepository securityContextRepository,
            com.Santhosh1802.ProjectManagement.auth.service.PasswordRecoveryService passwordRecoveryService,
            com.Santhosh1802.ProjectManagement.auth.service.EmailVerificationService emailVerificationService,
            @org.springframework.beans.factory.annotation.Autowired(required = false) com.Santhosh1802.ProjectManagement.superadmin.service.AccessPolicyService accessPolicyService
    ) {
        this.authService = authService;
        this.authenticationManager = authenticationManager;
        this.securityContextRepository = securityContextRepository;
        this.passwordRecoveryService = passwordRecoveryService;
        this.emailVerificationService = emailVerificationService;
        this.accessPolicyService = accessPolicyService;
    }

    /**
     * Registers a new user account.
     *
     * <p>
     * Accepts the user's registration details, validates the request,
     * and delegates user creation to the {@link AuthService}.
     * </p>
     *
     * <p>
     * This endpoint is publicly accessible because the user does not
     * need to be authenticated to create an account.
     * </p>
     *
     * @param registerUserRequest registration details including first name,
     *                            last name, email, and password
     * @return {@link ResponseEntity} containing the registration response
     * with HTTP status {@code 201 CREATED}
     * @apiNote Endpoint: {@code POST /api/auth/register}
     */
    @PostMapping("/register")
    public ResponseEntity<ApiResponse<RegisterUserResponse>> register(
            @Valid @RequestBody RegisterUserRequest registerUserRequest
    ) {
        RegisterUserResponse registerUserResponse =
                authService.registerUser(registerUserRequest);

        ApiResponse<RegisterUserResponse> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.CREATED.value(),
                "User registered successfully",
                registerUserResponse
        );

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    /**
     * Authenticates a user and creates an authenticated session.
     *
     * <p>
     * The supplied email and password are authenticated using Spring
     * Security's {@link AuthenticationManager}. When authentication
     * succeeds, the authenticated {@link SecurityContext} is stored
     * using the configured {@link SecurityContextRepository}, allowing
     * the user to remain authenticated across subsequent requests.
     * </p>
     *
     * <p>
     * After successful authentication, the user's last login timestamp
     * is updated through the {@link AuthService}.
     * </p>
     *
     * @param loginUserRequest login credentials containing the user's
     *                         email and password
     * @param httpRequest      current HTTP request used when storing the
     *                         security context
     * @param httpResponse     current HTTP response used when storing the
     *                         security context
     * @return {@link ResponseEntity} containing the authenticated user's
     * information with HTTP status {@code 200 OK}
     * @throws org.springframework.security.core.AuthenticationException when the supplied credentials are invalid
     * @apiNote Endpoint: {@code POST /api/auth/login}
     */
    @PostMapping("/login")
    public ResponseEntity<ApiResponse<GetUserResponse>> login(
            @Valid @RequestBody LoginUserRequest loginUserRequest,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginUserRequest.getEmail(),
                        loginUserRequest.getPassword()
                )
        );

        if (authService.isMfaEnabledForEmail(loginUserRequest.getEmail())) {
            String mfaCode = loginUserRequest.getMfaCode();
            if (mfaCode == null || mfaCode.isBlank()) {
                ApiResponse<GetUserResponse> mfaRequiredResponse = new ApiResponse<>(
                        LocalDateTime.now(),
                        HttpStatus.ACCEPTED.value(),
                        "MFA_REQUIRED",
                        null
                );
                return ResponseEntity.status(HttpStatus.ACCEPTED).body(mfaRequiredResponse);
            }
            authService.verifyMfaForLogin(loginUserRequest.getEmail(), mfaCode);
        }

        SecurityContext context =
                SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        securityContextRepository.saveContext(
                context,
                httpRequest,
                httpResponse
        );

        GetUserResponse user =
                authService.updateLoginDetails(loginUserRequest);

        ApiResponse<GetUserResponse> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "User logged in successfully",
                user
        );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    /**
     * Logs out the currently authenticated user.
     *
     * <p>
     * Clears the current {@link SecurityContext} and saves an empty
     * security context using the configured {@link SecurityContextRepository}.
     * This removes the authentication associated with the current session.
     * </p>
     *
     * @param httpRequest  current HTTP request associated with the
     *                     authenticated session
     * @param httpResponse current HTTP response used when saving the
     *                     updated security context
     * @return {@link ResponseEntity} containing {@code true} when the
     * logout operation is completed, with HTTP status
     * {@code 200 OK}
     * @apiNote Endpoint: {@code POST /api/auth/logout}
     */
    @PostMapping("/logout")
    public ResponseEntity<ApiResponse<Boolean>> logout(
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        SecurityContextHolder.clearContext();

        securityContextRepository.saveContext(
                SecurityContextHolder.createEmptyContext(),
                httpRequest,
                httpResponse
        );

        jakarta.servlet.http.HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }

        ApiResponse<Boolean> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "User logged out",
                true
        );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    /**
     * Retrieves the profile of the currently authenticated user.
     *
     * <p>
     * Spring Security provides the current {@link Authentication}
     * object for the request. If authentication is missing or invalid,
     * a {@link UserNotAuthenticatedException} is thrown.
     * </p>
     *
     * <p>
     * This endpoint is used by the frontend upon page refresh/initialization
     * to restore the authenticated user's profile and roles.
     * </p>
     *
     * @param authentication current Spring Security authentication
     *                       associated with the request
     * @return {@link ResponseEntity} containing the authenticated user's profile,
     * with HTTP status {@code 200 OK}
     * @throws UserNotAuthenticatedException when no authenticated user is associated with the request
     * @apiNote Endpoint: {@code GET /api/auth/me}
     */
    @GetMapping("/me")
    public ResponseEntity<ApiResponse<GetUserResponse>> getCurrentUser(
            Authentication authentication
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UserNotAuthenticatedException(
                    "User not authenticated"
            );
        }

        GetUserResponse user = authService.getAuthenticatedUser(authentication.getName());

        ApiResponse<GetUserResponse> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "User Authenticated",
                user
        );

        return ResponseEntity
                .status(HttpStatus.OK)
                .body(response);
    }

    /**
     * Returns the CSRF token associated with the current request.
     *
     * <p>
     * The frontend uses this endpoint to obtain the CSRF token required
     * for protected state-changing requests such as POST, PUT, and DELETE.
     * </p>
     *
     * <p>
     * The CSRF token is generated and managed by Spring Security through
     * the configured {@link org.springframework.security.web.csrf.CsrfTokenRepository}.
     * </p>
     *
     * @param csrfToken CSRF token generated or resolved by Spring Security
     * @return the current {@link CsrfToken}
     * @apiNote Endpoint: {@code GET /api/auth/csrf}
     */
    @GetMapping("/csrf")
    public CsrfToken csrf(CsrfToken csrfToken) {
        return csrfToken;
    }

    /**
     * Initiates a password reset request.
     * Returns a constant generic response for both registered and unregistered emails
     * to prevent user enumeration attacks.
     */
    @PostMapping("/forgot-password")
    public ResponseEntity<ApiResponse<String>> forgotPassword(
            @Valid @RequestBody com.Santhosh1802.ProjectManagement.auth.dto.request.ForgotPasswordRequest request
    ) {
        String message = passwordRecoveryService.initiatePasswordReset(request);
        ApiResponse<String> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                message,
                message
        );
        return ResponseEntity.ok(response);
    }

    /**
     * Completes password reset using a high-entropy single-use token.
     * Atomically consumes the token and updates the user's password.
     */
    @PostMapping("/reset-password")
    public ResponseEntity<ApiResponse<String>> resetPassword(
            @Valid @RequestBody com.Santhosh1802.ProjectManagement.auth.dto.request.ResetPasswordRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        passwordRecoveryService.resetPassword(request);

        // Invalidate current session if one exists to enforce fresh login
        jakarta.servlet.http.HttpSession session = httpRequest.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        securityContextRepository.saveContext(SecurityContextHolder.createEmptyContext(), httpRequest, httpResponse);

        ApiResponse<String> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Password successfully reset. You can now log in with your new password.",
                "Password successfully reset"
        );
        return ResponseEntity.ok(response);
    }

    /**
     * Verifies user email via POST body with token.
     */
    @PostMapping("/verify-otp")
    public ResponseEntity<ApiResponse<String>> verifyEmailOtp(
            @Valid @RequestBody com.Santhosh1802.ProjectManagement.auth.dto.request.VerifyOtpRequest request
    ) {
        emailVerificationService.verifyEmailWithOtp(request);
        ApiResponse<String> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Email successfully verified. Thank you!",
                "Email verified"
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/verify-email")
    public ResponseEntity<ApiResponse<String>> verifyEmail(
            @Valid @RequestBody com.Santhosh1802.ProjectManagement.auth.dto.request.VerifyEmailRequest request
    ) {
        emailVerificationService.verifyEmail(request);
        ApiResponse<String> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Email successfully verified. Thank you!",
                "Email verified"
        );
        return ResponseEntity.ok(response);
    }

    /**
     * Verifies user email via GET query parameter (for direct email link clicks).
     */
    @GetMapping("/verify-email")
    public ResponseEntity<ApiResponse<String>> verifyEmailGet(
            @RequestParam("token") String token
    ) {
        com.Santhosh1802.ProjectManagement.auth.dto.request.VerifyEmailRequest request =
                new com.Santhosh1802.ProjectManagement.auth.dto.request.VerifyEmailRequest(token);
        emailVerificationService.verifyEmail(request);
        ApiResponse<String> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Email successfully verified. Thank you!",
                "Email verified"
        );
        return ResponseEntity.ok(response);
    }

    /**
     * Resends email verification link with rate limiting and anti-enumeration generic response.
     */
    @PostMapping("/resend-verification")
    public ResponseEntity<ApiResponse<String>> resendVerification(
            @Valid @RequestBody com.Santhosh1802.ProjectManagement.auth.dto.request.ResendVerificationRequest request
    ) {
        String message = emailVerificationService.resendVerification(request);
        ApiResponse<String> response = new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                message,
                message
        );
        return ResponseEntity.ok(response);
    }

    @PostMapping("/mfa/setup")
    public ResponseEntity<ApiResponse<java.util.Map<String, Object>>> setupMfa(
            Authentication authentication
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UserNotAuthenticatedException("User not authenticated");
        }
        java.util.Map<String, Object> setupData = authService.initiateMfaSetup(authentication.getName());
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "MFA setup initialized",
                setupData
        ));
    }

    @PostMapping("/mfa/enable")
    public ResponseEntity<ApiResponse<GetUserResponse>> enableMfa(
            @RequestBody java.util.Map<String, String> body,
            Authentication authentication
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UserNotAuthenticatedException("User not authenticated");
        }
        String code = body != null ? body.get("code") : null;
        GetUserResponse updated = authService.enableMfa(authentication.getName(), code);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Two-factor authentication enabled successfully",
                updated
        ));
    }

    @PostMapping("/mfa/disable")
    public ResponseEntity<ApiResponse<GetUserResponse>> disableMfa(
            @RequestBody java.util.Map<String, String> body,
            Authentication authentication
    ) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new UserNotAuthenticatedException("User not authenticated");
        }
        String password = body != null ? body.get("password") : null;
        GetUserResponse updated = authService.disableMfa(authentication.getName(), password);
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Two-factor authentication disabled",
                updated
        ));
    }

    @GetMapping("/access-policy")
    public ResponseEntity<ApiResponse<com.Santhosh1802.ProjectManagement.superadmin.dto.AccessControlPolicyDto>> getActiveAccessPolicy() {
        com.Santhosh1802.ProjectManagement.superadmin.dto.AccessControlPolicyDto policy =
                accessPolicyService != null
                        ? accessPolicyService.getPolicy()
                        : new com.Santhosh1802.ProjectManagement.superadmin.dto.AccessControlPolicyDto(
                        true, true, true, true, true, true, true, true, true, false,
                        3, 5, 3, 25, 50, 25, -1, -1, -1, 50, "system", java.time.Instant.now());
        return ResponseEntity.ok(new ApiResponse<>(
                LocalDateTime.now(),
                HttpStatus.OK.value(),
                "Access control policy retrieved",
                policy
        ));
    }
}