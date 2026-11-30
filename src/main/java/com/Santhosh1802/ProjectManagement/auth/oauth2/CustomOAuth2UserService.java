package com.Santhosh1802.ProjectManagement.auth.oauth2;

import com.Santhosh1802.ProjectManagement.users.entity.User;
import com.Santhosh1802.ProjectManagement.auth.entity.UserOAuthIdentity;
import com.Santhosh1802.ProjectManagement.auth.repository.UserOAuthIdentityRepository;
import com.Santhosh1802.ProjectManagement.users.repository.UserRepository;
import com.Santhosh1802.ProjectManagement.users.entity.UserRole;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;

import java.time.Instant;
import java.util.*;

@Service
@ConditionalOnClass(DefaultOAuth2UserService.class)
public class CustomOAuth2UserService extends DefaultOAuth2UserService {

    private static final Logger log = LoggerFactory.getLogger(CustomOAuth2UserService.class);

    private final UserRepository userRepository;
    private final UserOAuthIdentityRepository userOAuthIdentityRepository;
    private final PasswordEncoder passwordEncoder;
    private final RestTemplate restTemplate;

    public CustomOAuth2UserService(
            UserRepository userRepository,
            UserOAuthIdentityRepository userOAuthIdentityRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.userOAuthIdentityRepository = userOAuthIdentityRepository;
        this.passwordEncoder = passwordEncoder;
        this.restTemplate = new RestTemplate();
    }

    @Override
    @Transactional
    public OAuth2User loadUser(OAuth2UserRequest userRequest) throws OAuth2AuthenticationException {
        OAuth2User oAuth2User = super.loadUser(userRequest);
        String registrationId = userRequest.getClientRegistration().getRegistrationId().toLowerCase();

        String providerUserId;
        String email;
        boolean isEmailVerified;
        String firstName = null;
        String lastName = null;

        Map<String, Object> attributes = oAuth2User.getAttributes();

        if ("google".equalsIgnoreCase(registrationId)) {
            providerUserId = (String) attributes.get("sub");
            email = (String) attributes.get("email");
            isEmailVerified = Boolean.TRUE.equals(attributes.get("email_verified"));
            firstName = (String) attributes.get("given_name");
            lastName = (String) attributes.get("family_name");
            if (firstName == null) {
                firstName = (String) attributes.get("name");
            }
        } else if ("github".equalsIgnoreCase(registrationId)) {
            Object idObj = attributes.get("id");
            providerUserId = idObj != null ? String.valueOf(idObj) : null;
            email = (String) attributes.get("email");
            isEmailVerified = true; // GitHub verified status resolved below if private

            if (email == null || email.isBlank()) {
                // If primary email is private on GitHub profile, query GitHub user emails endpoint
                email = fetchGitHubPrimaryVerifiedEmail(userRequest.getAccessToken().getTokenValue());
            }

            String fullName = (String) attributes.get("name");
            if (fullName != null && !fullName.isBlank()) {
                String[] parts = fullName.trim().split("\\s+", 2);
                firstName = parts[0];
                lastName = parts.length > 1 ? parts[1] : "";
            } else {
                firstName = (String) attributes.get("login");
                lastName = "";
            }
        } else {
            throw new OAuth2AuthenticationException(new OAuth2Error("unsupported_provider", "Provider " + registrationId + " is not supported.", null));
        }

        if (providerUserId == null || providerUserId.isBlank()) {
            throw new OAuth2AuthenticationException(new OAuth2Error("missing_provider_id", "Provider user ID is missing from response.", null));
        }

        if (email == null || email.isBlank()) {
            throw new OAuth2AuthenticationException(new OAuth2Error("missing_email", "Email is required for authentication but was not provided by " + registrationId + ".", null));
        }

        if (!isEmailVerified) {
            throw new OAuth2AuthenticationException(new OAuth2Error("unverified_provider_email", "The email address on your " + registrationId + " account is not verified. Please verify it with the provider first.", null));
        }

        email = email.trim().toLowerCase();

        // 1. Check if OAuth identity is already linked
        Optional<UserOAuthIdentity> identityOpt = userOAuthIdentityRepository.findByProviderAndProviderUserId(registrationId, providerUserId);

        User user;
        if (identityOpt.isPresent()) {
            user = identityOpt.get().getUser();
            if (!Boolean.TRUE.equals(user.getIsActive())) {
                throw new OAuth2AuthenticationException(new OAuth2Error("account_deactivated", "Your account is deactivated.", null));
            }
            user.setLastLoginAt(Instant.now());
            userRepository.save(user);
        } else {
            // 2. Safe account linking: Check if an account already exists with this verified email
            Optional<User> existingUserOpt = userRepository.findByEmail(email);

            if (existingUserOpt.isPresent()) {
                user = existingUserOpt.get();
                if (!Boolean.TRUE.equals(user.getIsActive())) {
                    throw new OAuth2AuthenticationException(new OAuth2Error("account_deactivated", "Your account is deactivated.", null));
                }
                // Link new OAuth identity to existing verified user
                UserOAuthIdentity newIdentity = new UserOAuthIdentity();
                newIdentity.setUser(user);
                newIdentity.setProvider(registrationId);
                newIdentity.setProviderUserId(providerUserId);
                newIdentity.setProviderEmail(email);
                userOAuthIdentityRepository.save(newIdentity);

                // Ensure local user email_verified is true
                user.setEmailVerified(true);
                user.setLastLoginAt(Instant.now());
                userRepository.save(user);

                log.info("Linked new OAuth provider {} to existing user id {}", registrationId, user.getId());
            } else {
                // 3. Register new user from OAuth provider
                user = new User();
                user.setFirstName(firstName != null && !firstName.isBlank() ? firstName : "User");
                user.setLastName(lastName != null ? lastName : "");
                user.setEmail(email);
                user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString())); // Non-guessable random password
                user.setUserRole(UserRole.USER);
                user.setIsActive(true);
                user.setEmailVerified(true); // Verified by OAuth provider
                user.setLastLoginAt(Instant.now());

                User createdUser = userRepository.save(user);

                UserOAuthIdentity newIdentity = new UserOAuthIdentity();
                newIdentity.setUser(createdUser);
                newIdentity.setProvider(registrationId);
                newIdentity.setProviderUserId(providerUserId);
                newIdentity.setProviderEmail(email);
                userOAuthIdentityRepository.save(newIdentity);

                log.info("Registered new user id {} via OAuth provider {}", createdUser.getId(), registrationId);
            }
        }

        String userNameAttributeName = userRequest.getClientRegistration().getProviderDetails()
                .getUserInfoEndpoint().getUserNameAttributeName();

        Map<String, Object> enhancedAttributes = new HashMap<>(attributes);
        enhancedAttributes.put("email", user.getEmail());
        enhancedAttributes.put("user_id", user.getId().toString());

        return new DefaultOAuth2User(
                Collections.singletonList(new SimpleGrantedAuthority("ROLE_" + user.getUserRole().name())),
                enhancedAttributes,
                userNameAttributeName
        );
    }

    private String fetchGitHubPrimaryVerifiedEmail(String accessToken) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setBearerAuth(accessToken);
            headers.set("Accept", "application/vnd.github.v3+json");
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    "https://api.github.com/user/emails",
                    HttpMethod.GET,
                    entity,
                    new ParameterizedTypeReference<>() {}
            );

            if (response.getBody() != null) {
                for (Map<String, Object> emailObj : response.getBody()) {
                    boolean verified = Boolean.TRUE.equals(emailObj.get("verified"));
                    boolean primary = Boolean.TRUE.equals(emailObj.get("primary"));
                    if (verified && primary) {
                        return (String) emailObj.get("email");
                    }
                }
                for (Map<String, Object> emailObj : response.getBody()) {
                    if (Boolean.TRUE.equals(emailObj.get("verified"))) {
                        return (String) emailObj.get("email");
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Failed to fetch private GitHub email: {}", e.getMessage());
        }
        return null;
    }
}
