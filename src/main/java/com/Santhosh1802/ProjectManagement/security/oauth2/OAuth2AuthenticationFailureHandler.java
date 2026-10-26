package com.Santhosh1802.ProjectManagement.security.oauth2;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationFailureHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Component
@ConditionalOnClass(SimpleUrlAuthenticationFailureHandler.class)
public class OAuth2AuthenticationFailureHandler extends SimpleUrlAuthenticationFailureHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2AuthenticationFailureHandler.class);

    private final String frontendUrl;

    public OAuth2AuthenticationFailureHandler(
            @Value("${app.frontend.url:${APP_FRONTEND_URL:http://localhost:4321}}") String frontendUrl
    ) {
        this.frontendUrl = frontendUrl != null ? frontendUrl.replaceAll("/+$", "") : "http://localhost:4321";
    }

    @Override
    public void onAuthenticationFailure(
            HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException exception
    ) throws IOException {
        String errorCode = "oauth_failed";
        if (exception instanceof OAuth2AuthenticationException oauthEx) {
            if (oauthEx.getError() != null && oauthEx.getError().getErrorCode() != null) {
                errorCode = oauthEx.getError().getErrorCode();
            }
        }

        log.warn("OAuth2 authentication failed: {}", exception.getMessage());

        String targetUrl = frontendUrl + "/login?error=" + URLEncoder.encode(errorCode, StandardCharsets.UTF_8);
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}
