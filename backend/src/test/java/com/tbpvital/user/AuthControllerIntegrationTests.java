
package com.tbpvital.user;

import com.tbpvital.user.dto.LoginRequest;
import com.tbpvital.user.dto.RegisterRequest;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    private String uniqueEmail() {
        return "test-" + UUID.randomUUID() + "@tbpvital.com";
    }

    private void registerUser(String email) throws Exception {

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
    }

    @Test
    void registerWithValidDataReturns201() throws Exception {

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
