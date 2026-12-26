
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
                    "password": "Test12345!"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated());
    }

    @Test
    void registerWithValidDataReturns201() throws Exception {

        String email = uniqueEmail();

        String request = """
                {
                    "email": "%s",
                    "password": "Test12345!"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.id").exists());
    }

    @Test
    void registerWithExistingEmailReturns409() throws Exception {

        String email = uniqueEmail();

        registerUser(email);

        String request = """
                {
                    "email": "%s",
                    "password": "Test12345!"
                }
                """.formatted(email);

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
                .andExpect(jsonPath("$.email").value(email));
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
    void registerWithInvalidEmailReturns400() throws Exception {

        String request = """
                {
                    "email": "email-invalid",
                    "password": "Test12345!"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }
}
