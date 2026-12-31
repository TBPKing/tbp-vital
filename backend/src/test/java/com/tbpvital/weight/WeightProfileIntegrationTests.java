
package com.tbpvital.weight;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class WeightProfileIntegrationTests {

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.tbpvital.user.VerificationEmailSender verificationEmailSender;


    @Autowired
    private MockMvc mockMvc;

    private record TestUser(String token) {
    }

    private TestUser registerAndLogin() throws Exception {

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

        String response = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Matcher matcher = Pattern.compile(
                "\"accessToken\"\\s*:\\s*\"([^\"]+)\""
        ).matcher(response);

        if (!matcher.find()) {
            throw new IllegalStateException("Tokenul JWT nu a fost gasit");
        }

        return new TestUser(matcher.group(1));
    }

    private void createProfile(TestUser user, String weight)
            throws Exception {

        String request = """
                {
                    "birthDate": "%s",
                    "sex": "MALE",
                    "heightCm": 180.0,
                    "weightKg": %s,
                    "activityLevel": "MODERATE",
                    "fitnessGoal": "GAIN_MUSCLE"
                }
                """.formatted(LocalDate.now().minusYears(25), weight);

        mockMvc.perform(put("/api/users/me/profile")
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk());
    }

    private String createWeight(
            TestUser user,
            String weight,
            LocalDate date
    ) throws Exception {

        String request = """
                {
                    "weightKg": %s,
                    "measurementDate": "%s"
                }
                """.formatted(weight, date);

        MvcResult result = mockMvc.perform(post("/api/weight")
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andReturn();

        Matcher matcher = Pattern.compile(
                "\"id\"\\s*:\\s*(\\d+)"
        ).matcher(result.getResponse().getContentAsString());

        if (!matcher.find()) {
            throw new IllegalStateException("ID-ul greutatii nu a fost gasit");
        }

        return matcher.group(1);
    }

    private void updateWeight(
            TestUser user,
            String id,
            String weight,
            LocalDate date
    ) throws Exception {

        String request = """
                {
                    "weightKg": %s,
                    "measurementDate": "%s"
                }
                """.formatted(weight, date);

        mockMvc.perform(put("/api/weight/" + id)
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk());
    }

    private void assertProfileWeight(TestUser user, double expectedWeight)
            throws Exception {

        mockMvc.perform(get("/api/users/me/profile")
                        .header("Authorization", "Bearer " + user.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(expectedWeight));
    }

    @Test
    void latestMeasurementSynchronizesProfileEvenWhenOlderEntryIsAddedLater()
            throws Exception {

        TestUser user = registerAndLogin();

        createProfile(user, "80.0");

        // Adaugam mai intai masuratoarea recenta.
        createWeight(
                user,
                "86.50",
                LocalDate.now().minusDays(2)
        );

        assertProfileWeight(user, 86.50);

        // Adaugam ulterior o masuratoare mai veche.
        createWeight(
                user,
                "82.00",
                LocalDate.now().minusDays(10)
        );

        // Profilul trebuie sa pastreze cea mai recenta masuratoare.
        assertProfileWeight(user, 86.50);
    }

    @Test
    void updatingAndDeletingLatestMeasurementSynchronizesProfile()
            throws Exception {

        TestUser user = registerAndLogin();

        createProfile(user, "80.0");

        String olderId = createWeight(
                user,
                "82.00",
                LocalDate.now().minusDays(10)
        );

        String latestId = createWeight(
                user,
                "86.50",
                LocalDate.now().minusDays(2)
        );

        assertProfileWeight(user, 86.50);

        // Modificam ultima masuratoare.
        updateWeight(
                user,
                latestId,
                "88.00",
                LocalDate.now().minusDays(2)
        );

        assertProfileWeight(user, 88.00);

        // Stergem ultima masuratoare.
        mockMvc.perform(delete("/api/weight/" + latestId)
                        .header("Authorization", "Bearer " + user.token()))
                .andExpect(status().isNoContent());

        // Profilul revine la masuratoarea anterioara.
        assertProfileWeight(user, 82.00);

        // Verificam si ca masuratoarea anterioara exista in continuare.
        mockMvc.perform(get("/api/weight/" + olderId)
                        .header("Authorization", "Bearer " + user.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(82.00));
    }

    @Test
    void savingProfileUsesLatestWeightFromHistory()
            throws Exception {

        TestUser user = registerAndLogin();

        createProfile(user, "80.0");

        createWeight(
                user,
                "87.50",
                LocalDate.now().minusDays(1)
        );

        // Trimitem 75 kg in cererea de profil,
        // dar istoricul contine o masuratoare mai recenta.
        String request = """
                {
                    "birthDate": "%s",
                    "sex": "MALE",
                    "heightCm": 180.0,
                    "weightKg": 75.0,
                    "activityLevel": "MODERATE",
                    "fitnessGoal": "GAIN_MUSCLE"
                }
                """.formatted(LocalDate.now().minusYears(25));

        mockMvc.perform(put("/api/users/me/profile")
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(87.50));

        assertProfileWeight(user, 87.50);
    }
}
