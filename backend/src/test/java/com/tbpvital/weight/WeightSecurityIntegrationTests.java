
package com.tbpvital.weight;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WeightSecurityIntegrationTests {

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.tbpvital.user.VerificationEmailSender verificationEmailSender;


    @Autowired
    private MockMvc mockMvc;

    private String registerAndLogin() throws Exception {

        String email = "test-" + UUID.randomUUID() + "@tbpvital.com";

        String registerRequest = """
                {
                    "email": "%s",
                    "password": "Test12345!",
                    "displayName": "%s"
                }
                """.formatted(email, "User-" + UUID.randomUUID());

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

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn();

        return extractValue(
                result.getResponse().getContentAsString(),
                "\"accessToken\"\\s*:\\s*\"([^\"]+)\""
        );
    }

    private String extractValue(String json, String regex) {

        Matcher matcher = Pattern.compile(regex).matcher(json);

        if (!matcher.find()) {
            throw new IllegalStateException(
                    "Nu am putut extrage valoarea din raspuns: " + json
            );
        }

        return matcher.group(1);
    }

    @Test
    void userCannotAccessModifyOrDeleteAnotherUsersWeight()
            throws Exception {

        // Cream doi utilizatori si obtinem tokenurile lor.
        String tokenA = registerAndLogin();
        String tokenB = registerAndLogin();

        // Utilizatorul A adauga o inregistrare de greutate.
        String weightRequest = """
                {
                    "weightKg": 86.50,
                    "measurementDate": "%s"
                }
                """.formatted(LocalDate.now().minusDays(1));

        MvcResult createResult = mockMvc.perform(post("/api/weight")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(weightRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.weightKg").value(86.50))
                .andReturn();

        String response = createResult.getResponse().getContentAsString();

        String weightId = extractValue(
                response,
                "\"id\"\\s*:\\s*(\\d+)"
        );

        // B nu poate vedea inregistrarea lui A.
        mockMvc.perform(get("/api/weight/" + weightId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));

        // B nu poate modifica inregistrarea lui A.
        String updateRequest = """
                {
                    "weightKg": 90.00,
                    "measurementDate": "%s"
                }
                """.formatted(LocalDate.now().minusDays(1));

        mockMvc.perform(put("/api/weight/" + weightId)
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isNotFound());

        // B nu poate sterge inregistrarea lui A.
        mockMvc.perform(delete("/api/weight/" + weightId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // A inca poate accesa inregistrarea originala.
        mockMvc.perform(get("/api/weight/" + weightId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(86.50));
    }
}
