package com.tbpvital.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;

@Service
public class EmailVerificationService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private final UserRepository userRepository;
    private final EmailVerificationTokenRepository tokenRepository;
    private final VerificationEmailSender emailSender;
    private final String baseUrl;

    public EmailVerificationService(UserRepository userRepository,
                                    EmailVerificationTokenRepository tokenRepository,
                                    VerificationEmailSender emailSender,
                                    @Value("${app.email.verification-base-url:http://localhost:8080}") String baseUrl) {
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.emailSender = emailSender;
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    @Transactional
    public void createAndSend(UserAccount user) {
        tokenRepository.deleteByUserId(user.getId());
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        tokenRepository.save(new EmailVerificationToken(user.getId(), hash(rawToken), LocalDateTime.now().plusHours(24)));
        String url = baseUrl + "/api/auth/verify-email?token=" + rawToken;
        emailSender.sendVerificationEmail(user.getEmail(), url);
    }

    @Transactional
    public void verify(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Link de confirmare invalid.");
        }
        EmailVerificationToken token = tokenRepository.findByTokenHash(hash(rawToken))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Linkul de confirmare este invalid sau a fost deja folosit."));
        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            tokenRepository.delete(token);
            throw new ResponseStatusException(HttpStatus.GONE, "Linkul de confirmare a expirat. Solicită unul nou.");
        }
        UserAccount user = userRepository.findById(token.getUserId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Contul nu a fost găsit."));
        user.setEmailVerified(true);
        userRepository.save(user);
        tokenRepository.delete(token);
    }

    @Transactional(readOnly = true)
    public boolean isVerified(String email) {
        return userRepository.findByEmail(email).map(UserAccount::isEmailVerified).orElse(false);
    }

    @Transactional
    public void resend(String email) {
        userRepository.findByEmail(email.trim().toLowerCase()).ifPresent(user -> {
            if (!user.isEmailVerified()) createAndSend(user);
        });
    }

    private String hash(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            StringBuilder result = new StringBuilder();
            for (byte b : digest) result.append(String.format("%02x", b));
            return result.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Nu s-a putut procesa tokenul.", exception);
        }
    }
}
