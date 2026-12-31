
package com.tbpvital.user;

import com.tbpvital.user.dto.LoginRequest;
import com.tbpvital.user.dto.RegisterRequest;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.verify;
import org.mockito.ArgumentCaptor;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@org.springframework.test.context.TestPropertySource(properties = "app.email.require-verification=true")
@AutoConfigureMockMvc
class AuthControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @MockitoBean
    private VerificationEmailSender verificationEmailSender;

    private String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@tbpvital.com";
    }

    private void registerUser(String email) throws Exception {
        doNothing().when(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());

        String request = """
                {
                    "email": "%s",
                    "password": "Test12345!",
                    "displayName": "%s"
                }
                """.formatted(email, email.substring(0, email.indexOf('@')));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());
        UserAccount user = userRepository.findByEmail(email).orElseThrow();
        user.setEmailVerified(true);
        userRepository.save(user);
    }

    @Test
    void registerWithValidDataReturns201() throws Exception {

        doNothing().when(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        String email = uniqueEmail();

        String username = "Ana-" + UUID.randomUUID();
        String request = """
                {
                    "email": "%s",
                    "password": "Test12345!",
                    "displayName": "%s"
                }
                """.formatted(email, username);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.displayName").value(username))
                .andExpect(jsonPath("$.hasProfilePhoto").value(false))
                .andExpect(jsonPath("$.id").exists());
    }

    @Test
    void registerWithExistingEmailReturns409() throws Exception {
        doNothing().when(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        String email = uniqueEmail();

        registerUser(email);

        String request = """
                {
                    "email": "%s",
                    "password": "Test12345!",
                    "displayName": "%s"
                }
                """.formatted(email, "User-" + UUID.randomUUID());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void loginWithCorrectPasswordReturnsJwt() throws Exception {

        String email = uniqueEmail();

        registerUser(email);

        String request = """
                {
                    "email": "%s",
                    "password": "Test12345!"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.displayName").value(email.substring(0, email.indexOf('@'))));
    }


    @Test
    void verificationLinkConfirmsEmailAndAllowsLogin() throws Exception {
        doNothing().when(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        String email = uniqueEmail();
        String username = "Verify-" + UUID.randomUUID();
        String register = """
                {"email":"%s","password":"Test12345!","displayName":"%s"}
                """.formatted(email, username);
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
                .andExpect(status().isCreated());

        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        verify(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.eq(email), urlCaptor.capture());
        String verificationUrl = urlCaptor.getValue();
        String token = verificationUrl.substring(verificationUrl.indexOf("token=") + 6);

        mockMvc.perform(get("/api/auth/verify-email").param("token", token))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("confirmată")));

        String login = """
                {"email":"%s","password":"Test12345!"}
                """.formatted(email);
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());

        mockMvc.perform(get("/api/auth/verify-email").param("token", token))
                .andExpect(status().isBadRequest());
    }

    @Test
    void expiredVerificationLinkReturns410() throws Exception {
        doNothing().when(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        String email = uniqueEmail();
        String register = """
                {"email":"%s","password":"Test12345!","displayName":"Expired-%s"}
                """.formatted(email, UUID.randomUUID());
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
                .andExpect(status().isCreated());
        UserAccount user = userRepository.findByEmail(email).orElseThrow();
        jdbcTemplate.update("UPDATE email_verification_tokens SET expires_at = CURRENT_TIMESTAMP - INTERVAL '1 hour' WHERE user_id = ?", user.getId());
        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        verify(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.eq(email), urlCaptor.capture());
        String token = urlCaptor.getValue().substring(urlCaptor.getValue().indexOf("token=") + 6);
        mockMvc.perform(get("/api/auth/verify-email").param("token", token))
                .andExpect(status().isGone());
    }

    @Test
    void resendVerificationCreatesNewLinkAndInvalidatesPreviousLink() throws Exception {
        doNothing().when(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        String email = uniqueEmail();
        String register = """
                {"email":"%s","password":"Test12345!","displayName":"Resend-%s"}
                """.formatted(email, UUID.randomUUID());
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/auth/resend-verification").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\"}"))
                .andExpect(status().isOk());
        ArgumentCaptor<String> urlCaptor = ArgumentCaptor.forClass(String.class);
        verify(verificationEmailSender, org.mockito.Mockito.times(2))
                .sendVerificationEmail(org.mockito.ArgumentMatchers.eq(email), urlCaptor.capture());
        java.util.List<String> urls = urlCaptor.getAllValues();
        String oldToken = urls.get(0).substring(urls.get(0).indexOf("token=") + 6);
        String newToken = urls.get(1).substring(urls.get(1).indexOf("token=") + 6);
        mockMvc.perform(get("/api/auth/verify-email").param("token", oldToken))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/auth/verify-email").param("token", newToken))
                .andExpect(status().isOk());
    }

    @Test
    void loginBeforeEmailVerificationReturns403() throws Exception {
        String email = uniqueEmail();
        doNothing().when(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        String register = """
                {"email":"%s","password":"Test12345!","displayName":"Blocked-%s"}
                """.formatted(email, UUID.randomUUID());
        mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content(register))
                .andExpect(status().isCreated());
        String login = """
                {"email":"%s","password":"Test12345!"}
                """.formatted(email);
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content(login))
                .andExpect(status().isForbidden());
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {

        String email = uniqueEmail();

        registerUser(email);

        String request = """
                {
                    "email": "%s",
                    "password": "WrongPassword123!"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

    @Test
    void registerWithDisplayNameLongerThan50CharactersReturns400() throws Exception {
        String request = """
                {
                    "email": "%s",
                    "password": "Test12345!",
                    "displayName": "%s"
                }
                """.formatted(uniqueEmail(), "A".repeat(51));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registerWithoutUsernameReturns400() throws Exception {
        String request = """
                {
                    "email": "%s",
                    "password": "Test12345!"
                }
                """.formatted(uniqueEmail());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void registerWithDuplicateUsernameReturns409IgnoringCase() throws Exception {
        doNothing().when(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        String emailOne = uniqueEmail();
        String emailTwo = uniqueEmail();
        String username = "Unique-" + UUID.randomUUID();

        String firstRequest = """
                {"email":"%s","password":"Test12345!","displayName":"%s"}
                """.formatted(emailOne, username);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(firstRequest))
                .andExpect(status().isCreated());

        String secondRequest = """
                {"email":"%s","password":"Test12345!","displayName":"%s"}
                """.formatted(emailTwo, username.toLowerCase());
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(secondRequest))
                .andExpect(status().isConflict());
    }

    @Test
    void usernameAvailabilityEndpointReflectsRegistration() throws Exception {
        doNothing().when(verificationEmailSender).sendVerificationEmail(org.mockito.ArgumentMatchers.anyString(), org.mockito.ArgumentMatchers.anyString());
        String username = "Availability-" + UUID.randomUUID();

        mockMvc.perform(get("/api/auth/username-availability").param("username", username))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));

        String request = """
                {"email":"%s","password":"Test12345!","displayName":"%s"}
                """.formatted(uniqueEmail(), username);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/auth/username-availability").param("username", username.toLowerCase()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void registerWithInvalidEmailReturns400() throws Exception {

        String request = """
                {
                    "email": "email-invalid",
                    "password": "Test12345!",
                    "displayName": "Invalid User"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
