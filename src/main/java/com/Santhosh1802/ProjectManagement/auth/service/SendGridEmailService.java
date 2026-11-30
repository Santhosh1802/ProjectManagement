package com.Santhosh1802.ProjectManagement.auth.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

@Service
public class SendGridEmailService implements EmailService {

    private static final Logger log = LoggerFactory.getLogger(SendGridEmailService.class);
    private static final String SENDGRID_API_URL = "https://api.sendgrid.com/v3/mail/send";

    private final String apiKey;
    private final String fromEmail;
    private final String frontendUrl;
    private final HttpClient httpClient;

    public SendGridEmailService(
            @Value("${sendgrid.api-key:${SENDGRID_API_KEY:}}") String apiKey,
            @Value("${sendgrid.from-email:${SENDGRID_FROM_EMAIL:noreply@devflow.app}}") String fromEmail,
            @Value("${app.frontend.url:${APP_FRONTEND_URL:http://localhost:4321}}") String frontendUrl
    ) {
        this.apiKey = apiKey != null ? apiKey.trim() : "";
        this.fromEmail = fromEmail != null && !fromEmail.isBlank() ? fromEmail.trim() : "noreply@devflow.app";
        this.frontendUrl = frontendUrl != null ? frontendUrl.replaceAll("/+$", "") : "http://localhost:4321";
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(10))
                .build();
    }

    @Override
    @Async
    public void sendPasswordResetEmail(String toEmail, String recipientName, String resetToken) {
        String resetUrl = frontendUrl + "/reset-password?token=" + resetToken;
        String subject = "Reset Your DevFlow Password";
        String htmlContent = buildPasswordResetHtml(recipientName, resetUrl);

        dispatchEmail(toEmail, subject, htmlContent, "password-reset");
    }

    @Override
    @Async
    public void sendVerificationEmail(String toEmail, String recipientName, String verificationToken) {
        sendVerificationEmail(toEmail, recipientName, verificationToken, null);
    }

    @Override
    @Async
    public void sendVerificationEmail(String toEmail, String recipientName, String verificationToken, String otp) {
        String verifyUrl = frontendUrl + "/verify-email?token=" + verificationToken;
        String subject = otp != null
                ? "Your DevFlow Verification Code: " + otp
                : "Verify Your DevFlow Account Email";
        String htmlContent = buildVerificationHtml(recipientName, verifyUrl, otp);

        if (apiKey.isBlank() && otp != null) {
            log.info("[EmailService: Mock Mode] Verification OTP for '{}': {}", toEmail, otp);
        }

        dispatchEmail(toEmail, subject, htmlContent, "email-verification");
    }

    @Override
    @Async
    public void sendWorkspaceInvitationEmail(String toEmail, String workspaceName, String inviterName, String rawToken) {
        String inviteUrl = frontendUrl + "/invite/accept?token=" + rawToken;
        String subject = "You're invited to join " + workspaceName + " on DevFlow";
        String htmlContent = buildInvitationHtml(workspaceName, inviterName, inviteUrl);

        dispatchEmail(toEmail, subject, htmlContent, "workspace-invitation");
    }

    private void dispatchEmail(String toEmail, String subject, String htmlContent, String flowType) {
        if (apiKey.isBlank()) {
            log.info("[EmailService: Mock Mode] {} email generated for recipient '{}'. SendGrid API key not configured.",
                    flowType, maskEmail(toEmail));
            return;
        }

        try {
            String payload = buildSendGridPayload(toEmail, subject, htmlContent);

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(SENDGRID_API_URL))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .timeout(Duration.ofSeconds(15))
                    .POST(HttpRequest.BodyPublishers.ofString(payload))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() >= 200 && response.statusCode() < 300) {
                log.info("Successfully delivered {} email to recipient '{}' via SendGrid (Status: {})",
                        flowType, maskEmail(toEmail), response.statusCode());
            } else {
                log.error("Failed to deliver {} email via SendGrid. HTTP Status: {}, Response: {}",
                        flowType, response.statusCode(), response.body());
            }
        } catch (Exception e) {
            log.error("Exception occurred while delivering {} email to '{}': {}", flowType, maskEmail(toEmail), e.getMessage());
        }
    }

    private String buildSendGridPayload(String toEmail, String subject, String htmlContent) {
        // Simple JSON escape for subject and content
        String escapedSubject = escapeJson(subject);
        String escapedContent = escapeJson(htmlContent);

        return String.format(
                "{\"personalizations\":[{\"to\":[{\"email\":\"%s\"}]}],\"from\":{\"email\":\"%s\",\"name\":\"DevFlow\"},\"subject\":\"%s\",\"content\":[{\"type\":\"text/html\",\"value\":\"%s\"}]}",
                escapeJson(toEmail),
                escapeJson(fromEmail),
                escapedSubject,
                escapedContent
        );
    }

    private String escapeJson(String input) {
        if (input == null) return "";
        return input.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\b", "\\b")
                .replace("\f", "\\f")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private String maskEmail(String email) {
        if (email == null || !email.contains("@")) return "***";
        int atIndex = email.indexOf('@');
        if (atIndex <= 1) return "***" + email.substring(atIndex);
        return email.charAt(0) + "***" + email.substring(atIndex - 1);
    }

    private String buildPasswordResetHtml(String recipientName, String resetUrl) {
        String name = (recipientName != null && !recipientName.isBlank()) ? recipientName : "there";
        return "<!DOCTYPE html>" +
                "<html><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                "<style>" +
                "body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; background-color: #0f172a; color: #f8fafc; margin: 0; padding: 24px; }" +
                ".container { max-width: 560px; margin: 0 auto; background: #1e293b; border-radius: 12px; padding: 36px; border: 1px solid #334155; }" +
                ".logo { font-size: 22px; font-weight: 700; color: #38bdf8; margin-bottom: 24px; }" +
                "h1 { font-size: 20px; font-weight: 600; margin-bottom: 16px; color: #f8fafc; }" +
                "p { font-size: 15px; line-height: 1.6; color: #94a3b8; margin-bottom: 24px; }" +
                ".button { display: inline-block; background-color: #2563eb; color: #ffffff !important; text-decoration: none; padding: 12px 24px; border-radius: 8px; font-weight: 500; font-size: 15px; }" +
                ".footer { font-size: 13px; color: #64748b; margin-top: 32px; border-top: 1px solid #334155; padding-top: 20px; line-height: 1.5; }" +
                "</style></head><body>" +
                "<div class='container'>" +
                "<div class='logo'>DevFlow</div>" +
                "<h1>Reset Your Password</h1>" +
                "<p>Hi " + escapeHtml(name) + ",</p>" +
                "<p>We received a request to reset your DevFlow account password. Click the button below to choose a new password. This link is single-use and will expire in <strong>15 minutes</strong>.</p>" +
                "<p><a href='" + escapeHtml(resetUrl) + "' class='button' target='_blank'>Reset Password</a></p>" +
                "<p>If you did not request a password reset, you can safely ignore this email. Your password will remain unchanged.</p>" +
                "<div class='footer'>DevFlow Project Management &bull; Built with security in mind.</div>" +
                "</div></body></html>";
    }

    private String buildVerificationHtml(String recipientName, String verifyUrl, String otp) {
        String name = (recipientName != null && !recipientName.isBlank()) ? recipientName : "there";
        String otpSection = (otp != null && !otp.isBlank())
                ? "<div style='background:#0f172a;border:1px solid #334155;border-radius:10px;padding:16px;text-align:center;margin:20px 0;'>"
                + "<div style='font-size:12px;text-transform:uppercase;letter-spacing:1.5px;color:#94a3b8;margin-bottom:6px;'>Verification Code</div>"
                + "<div style='font-size:30px;font-weight:700;letter-spacing:6px;color:#38bdf8;font-family:monospace;'>" + escapeHtml(otp) + "</div>"
                + "</div>"
                : "";
        return "<!DOCTYPE html>" +
                "<html><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                "<style>" +
                "body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; background-color: #0f172a; color: #f8fafc; margin: 0; padding: 24px; }" +
                ".container { max-width: 560px; margin: 0 auto; background: #1e293b; border-radius: 12px; padding: 36px; border: 1px solid #334155; }" +
                ".logo { font-size: 22px; font-weight: 700; color: #38bdf8; margin-bottom: 24px; }" +
                "h1 { font-size: 20px; font-weight: 600; margin-bottom: 16px; color: #f8fafc; }" +
                "p { font-size: 15px; line-height: 1.6; color: #94a3b8; margin-bottom: 24px; }" +
                ".button { display: inline-block; background-color: #2563eb; color: #ffffff !important; text-decoration: none; padding: 12px 24px; border-radius: 8px; font-weight: 500; font-size: 15px; }" +
                ".footer { font-size: 13px; color: #64748b; margin-top: 32px; border-top: 1px solid #334155; padding-top: 20px; line-height: 1.5; }" +
                "</style></head><body>" +
                "<div class='container'>" +
                "<div class='logo'>DevFlow</div>" +
                "<h1>Verify Your Email Address</h1>" +
                "<p>Hi " + escapeHtml(name) + ",</p>" +
                "<p>Thank you for signing up for DevFlow. Enter the 6-digit verification code below or click the verification button. This code expires in <strong>24 hours</strong>.</p>" +
                otpSection +
                "<p><a href='" + escapeHtml(verifyUrl) + "' class='button' target='_blank'>Verify Email</a></p>" +
                "<p>If you didn't create an account with DevFlow, you can safely disregard this email.</p>" +
                "<div class='footer'>DevFlow Project Management &bull; Built with security in mind.</div>" +
                "</div></body></html>";
    }

    private String buildInvitationHtml(String workspaceName, String inviterName, String inviteUrl) {
        String inviter = (inviterName != null && !inviterName.isBlank()) ? inviterName : "A team member";
        String orgName = (workspaceName != null && !workspaceName.isBlank()) ? workspaceName : "their organization";
        return "<!DOCTYPE html>" +
                "<html><head><meta charset='UTF-8'><meta name='viewport' content='width=device-width, initial-scale=1.0'>" +
                "<style>" +
                "body { font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Helvetica, Arial, sans-serif; background-color: #0f172a; color: #f8fafc; margin: 0; padding: 24px; }" +
                ".container { max-width: 560px; margin: 0 auto; background: #1e293b; border-radius: 12px; padding: 36px; border: 1px solid #334155; }" +
                ".logo { font-size: 22px; font-weight: 700; color: #38bdf8; margin-bottom: 24px; }" +
                "h1 { font-size: 20px; font-weight: 600; margin-bottom: 16px; color: #f8fafc; }" +
                "p { font-size: 15px; line-height: 1.6; color: #94a3b8; margin-bottom: 24px; }" +
                ".button { display: inline-block; background-color: #2563eb; color: #ffffff !important; text-decoration: none; padding: 12px 24px; border-radius: 8px; font-weight: 500; font-size: 15px; }" +
                ".footer { font-size: 13px; color: #64748b; margin-top: 32px; border-top: 1px solid #334155; padding-top: 20px; line-height: 1.5; }" +
                "</style></head><body>" +
                "<div class='container'>" +
                "<div class='logo'>DevFlow</div>" +
                "<h1>Workspace Invitation</h1>" +
                "<p>" + escapeHtml(inviter) + " has invited you to collaborate on <strong>" + escapeHtml(orgName) + "</strong> on DevFlow.</p>" +
                "<p>Click the button below to accept the invitation and access the workspace. This invitation expires in <strong>7 days</strong>.</p>" +
                "<p><a href='" + escapeHtml(inviteUrl) + "' class='button' target='_blank'>Accept Invitation</a></p>" +
                "<p>If you don't recognize the inviter or weren't expecting this invitation, you can safely ignore this email.</p>" +
                "<div class='footer'>DevFlow Project Management &bull; Built with security in mind.</div>" +
                "</div></body></html>";
    }

    private String escapeHtml(String text) {
        if (text == null) return "";
        return text.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&#39;");
    }
}
