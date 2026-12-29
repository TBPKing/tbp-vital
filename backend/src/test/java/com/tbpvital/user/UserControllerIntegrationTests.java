package com.tbpvital.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    private String registerAndLogin(String email) throws Exception {

        String registerRequest = """
                {
                    "email": "%s",
                    "password": "Test12345!"
                }
                """.formatted(email);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerRequest))
                .andExpect(status().isCreated());

        String loginRequest = """
                {
                    "email": "%s",
                    "password": "Test12345!"
                }
                """.formatted(email);

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Matcher matcher = Pattern
                .compile("\"accessToken\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(response);

        if (!matcher.find()) {
            throw new IllegalStateException("Tokenul JWT nu a fost gasit");
        }

        return matcher.group(1);
    }

    @Test
    void currentUserReturnsAuthenticatedUserData() throws Exception {

        String email = "user-" + UUID.randomUUID() + "@tbpvital.com";
        String token = registerAndLogin(email);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.email").value(email))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    void currentUserEndpointRequiresAuthentication() throws Exception {

        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void eachUserReceivesOnlyTheirOwnAccountData() throws Exception {

        String emailA = "user-a-" + UUID.randomUUID() + "@tbpvital.com";
        String emailB = "user-b-" + UUID.randomUUID() + "@tbpvital.com";

        String tokenA = registerAndLogin(emailA);
        String tokenB = registerAndLogin(emailB);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(emailA));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(emailB))
                .andExpect(jsonPath("$.email").value(org.hamcrest.Matchers.not(emailA)));
    }
}
