package com.Santhosh1802.ProjectManagement.security.oauth2;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
@ConditionalOnClass(SimpleUrlAuthenticationSuccessHandler.class)
public class OAuth2AuthenticationSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2AuthenticationSuccessHandler.class);

    private final SecurityContextRepository securityContextRepository;
    private final String frontendUrl;

    public OAuth2AuthenticationSuccessHandler(
            SecurityContextRepository securityContextRepository,
            @Value("${app.frontend.url:${APP_FRONTEND_URL:http://localhost:4321}}") String frontendUrl
    ) {
        this.securityContextRepository = securityContextRepository;
        this.frontendUrl = frontendUrl != null ? frontendUrl.replaceAll("/+$", "") : "http://localhost:4321";
    }

    @Override
    public void onAuthenticationSuccess(
            HttpServletRequest request,
            HttpServletResponse response,
            Authentication authentication
    ) throws IOException {
        SecurityContext context = SecurityContextHolder.getContext();
        securityContextRepository.saveContext(context, request, response);

        log.info("OAuth2 authentication succeeded for principal: {}", authentication.getName());
        clearAuthenticationAttributes(request);

        String targetUrl = frontendUrl + "/app/dashboard";
        getRedirectStrategy().sendRedirect(request, response, targetUrl);
    }
}
