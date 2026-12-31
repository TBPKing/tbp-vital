package com.tbpvital.user;

public interface VerificationEmailSender {
    void sendVerificationEmail(String recipient, String verificationUrl);
}
