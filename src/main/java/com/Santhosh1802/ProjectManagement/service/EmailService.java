package com.Santhosh1802.ProjectManagement.service;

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
     * @param recipientName The recipient's first name
     * @param verificationToken The unhashed raw verification token
     */
    void sendVerificationEmail(String toEmail, String recipientName, String verificationToken);
}
