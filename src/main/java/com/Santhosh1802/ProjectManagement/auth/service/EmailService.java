package com.Santhosh1802.ProjectManagement.auth.service;

public interface EmailService {

    /**
     * Sends a secure password reset link to the recipient.
     *
     * @param toEmail The recipient's email address
     * @param recipientName The recipient's first name (for personalization)
     * @param resetToken The unhashed raw reset token to construct the link
     */
    void sendPasswordResetEmail(String toEmail, String recipientName, String resetToken);

    /**
     * Sends an email verification link to the recipient.
     *
     * @param toEmail The recipient's email address
     * @param verificationToken The unhashed raw verification token
     */
    void sendVerificationEmail(String toEmail, String recipientName, String verificationToken);

    /**
     * Sends an email verification link and 6-digit OTP to the recipient.
     */
    default void sendVerificationEmail(String toEmail, String recipientName, String verificationToken, String otp) {
        sendVerificationEmail(toEmail, recipientName, verificationToken);
    }

    /**
     * Sends an invitation to join a workspace.
     *
     * @param toEmail The recipient's email address
     * @param workspaceName The organization or workspace name
     * @param inviterName The name of the user who sent the invite
     * @param rawToken The unhashed raw invitation token
     */
    void sendWorkspaceInvitationEmail(String toEmail, String workspaceName, String inviterName, String rawToken);
}
