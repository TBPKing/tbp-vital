package com.tbpvital.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Map;

@Component
public class ResendEmailSender implements VerificationEmailSender {
    private final RestClient restClient;
    private final String apiKey;
    private final String fromEmail;

    public ResendEmailSender(
            @Value("${app.email.resend.api-key:}") String apiKey,
            @Value("${app.email.from:}") String fromEmail
    ) {
        this.apiKey = apiKey;
        this.fromEmail = fromEmail;
        this.restClient = RestClient.builder().baseUrl("https://api.resend.com").build();
    }

    @Override
    public void sendVerificationEmail(String recipient, String verificationUrl) {
        if (apiKey.isBlank() || fromEmail.isBlank()) {
            throw new IllegalStateException("Configurarea Resend lipsește: RESEND_API_KEY și RESEND_FROM_EMAIL.");
        }
        String html = "<div style='font-family:Arial,sans-serif;max-width:560px;margin:auto;color:#111827'>"
                + "<h2>Confirmă adresa de email pentru TBP Vital</h2>"
                + "<p>Apasă butonul de mai jos pentru a confirma adresa de email. Linkul este valabil 24 de ore.</p>"
                + "<p><a href='" + verificationUrl + "' style='display:inline-block;padding:12px 20px;background:#16a34a;color:white;text-decoration:none;border-radius:8px'>Confirmă emailul</a></p>"
                + "<p>Dacă nu ai creat acest cont, poți ignora mesajul.</p></div>";
        restClient.post().uri("/emails")
                .header("Authorization", "Bearer " + apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("from", fromEmail, "to", java.util.List.of(recipient),
                        "subject", "Confirmă adresa de email - TBP Vital", "html", html))
                .retrieve().toBodilessEntity();
    }
}
