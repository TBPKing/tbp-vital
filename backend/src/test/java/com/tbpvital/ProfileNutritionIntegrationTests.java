
package com.tbpvital;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProfileNutritionIntegrationTests {

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.tbpvital.user.VerificationEmailSender verificationEmailSender;


    @Autowired
    private MockMvc mockMvc;

    private record TestUser(String email, String token) {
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

        return new TestUser(email, matcher.group(1));
    }

    private String extractId(String response) {

        Matcher matcher = Pattern.compile(
                "\"id\"\\s*:\\s*(\\d+)"
        ).matcher(response);

        if (!matcher.find()) {
            throw new IllegalStateException("ID-ul nu a fost gasit");
        }

        return matcher.group(1);
    }

    private void createProfile(TestUser user) throws Exception {

        String request = """
                {
                    "birthDate": "%s",
                    "sex": "MALE",
                    "heightCm": 180.0,
                    "weightKg": 80.0,
                    "activityLevel": "MODERATE",
                    "fitnessGoal": "GAIN_MUSCLE"
                }
                """.formatted(LocalDate.now().minusYears(25));

        mockMvc.perform(put("/api/users/me/profile")
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk());
    }

    // PROFILE

    @Test
    void profileCanBeCreatedUpdatedAndAccessIsIsolated() throws Exception {

        TestUser userA = registerAndLogin();
        TestUser userB = registerAndLogin();

        // Profilul nu exista initial.
        mockMvc.perform(get("/api/users/me/profile")
                        .header("Authorization", "Bearer " + userA.token()))
                .andExpect(status().isNotFound());

        // Crearea profilului.
        String createRequest = """
                {
                    "birthDate": "%s",
                    "sex": "MALE",
                    "heightCm": 180.0,
                    "weightKg": 80.0,
                    "activityLevel": "MODERATE",
                    "fitnessGoal": "GAIN_MUSCLE"
                }
                """.formatted(LocalDate.now().minusYears(25));

        mockMvc.perform(put("/api/users/me/profile")
                        .header("Authorization", "Bearer " + userA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sex").value("MALE"))
                .andExpect(jsonPath("$.heightCm").value(180.0))
                .andExpect(jsonPath("$.weightKg").value(80.0))
                .andExpect(jsonPath("$.activityLevel").value("MODERATE"))
                .andExpect(jsonPath("$.fitnessGoal").value("GAIN_MUSCLE"));

        // Citirea profilului.
        mockMvc.perform(get("/api/users/me/profile")
                        .header("Authorization", "Bearer " + userA.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(80.0));

        // Actualizarea profilului.
        String updateRequest = """
                {
                    "birthDate": "%s",
                    "sex": "FEMALE",
                    "heightCm": 175.0,
                    "weightKg": 75.0,
                    "activityLevel": "LIGHT",
                    "fitnessGoal": "MAINTAIN_WEIGHT"
                }
                """.formatted(LocalDate.now().minusYears(25));

        mockMvc.perform(put("/api/users/me/profile")
                        .header("Authorization", "Bearer " + userA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sex").value("FEMALE"))
                .andExpect(jsonPath("$.heightCm").value(175.0))
                .andExpect(jsonPath("$.weightKg").value(75.0))
                .andExpect(jsonPath("$.activityLevel").value("LIGHT"))
                .andExpect(jsonPath("$.fitnessGoal").value("MAINTAIN_WEIGHT"));

        // Utilizatorul B nu are acces la profilul utilizatorului A.
        mockMvc.perform(get("/api/users/me/profile")
                        .header("Authorization", "Bearer " + userB.token()))
                .andExpect(status().isNotFound());

        // Profilul utilizatorului A a ramas intact.
        mockMvc.perform(get("/api/users/me/profile")
                        .header("Authorization", "Bearer " + userA.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.weightKg").value(75.0));
    }

    // NUTRITION GOALS

    @Test
    void nutritionGoalsCanBeCalculatedUpdatedAndReset() throws Exception {

        TestUser user = registerAndLogin();

        createProfile(user);

        // Prima citire genereaza automat obiectivele.
        mockMvc.perform(get("/api/nutrition/goals")
                        .header("Authorization", "Bearer " + user.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("AUTOMATIC"))
                .andExpect(jsonPath("$.targetCalories").value(3078.0))
                .andExpect(jsonPath("$.targetProtein").value(144.0))
                .andExpect(jsonPath("$.targetCarbohydrates").value(481.5))
                .andExpect(jsonPath("$.targetFat").value(64.0));

        // Modificarea manuala a obiectivelor.
        String updateRequest = """
                {
                    "targetCalories": 2500.00,
                    "targetProtein": 160.00,
                    "targetCarbohydrates": 280.00,
                    "targetFat": 80.00
                }
                """;

        mockMvc.perform(put("/api/nutrition/goals")
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("MANUAL"))
                .andExpect(jsonPath("$.targetCalories").value(2500.0))
                .andExpect(jsonPath("$.targetProtein").value(160.0))
                .andExpect(jsonPath("$.targetCarbohydrates").value(280.0))
                .andExpect(jsonPath("$.targetFat").value(80.0));

        // Calcularea nu suprascrie obiectivele setate manual.
        mockMvc.perform(post("/api/nutrition/goals/calculate")
                        .header("Authorization", "Bearer " + user.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("MANUAL"))
                .andExpect(jsonPath("$.targetCalories").value(2500.0));

        // Resetarea readuce obiectivele automate.
        mockMvc.perform(post("/api/nutrition/goals/reset")
                        .header("Authorization", "Bearer " + user.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("AUTOMATIC"))
                .andExpect(jsonPath("$.targetCalories").value(3078.0))
                .andExpect(jsonPath("$.targetProtein").value(144.0))
                .andExpect(jsonPath("$.targetCarbohydrates").value(481.5))
                .andExpect(jsonPath("$.targetFat").value(64.0));
    }

    // DAILY NUTRITION SUMMARY

    @Test
    void dailySummaryCalculatesConsumedNutrientsAndProgress() throws Exception {

        TestUser user = registerAndLogin();

        createProfile(user);

        // Setam obiective cunoscute pentru a verifica exact procentele.
        String goalsRequest = """
                {
                    "targetCalories": 2000.00,
                    "targetProtein": 100.00,
                    "targetCarbohydrates": 200.00,
                    "targetFat": 70.00
                }
                """;

        mockMvc.perform(put("/api/nutrition/goals")
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(goalsRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("MANUAL"));

        // Cream un aliment cu valori nutritionale cunoscute per 100g.
        String foodRequest = """
                {
                    "name": "Test Food %s",
                    "calories": 200.00,
                    "protein": 20.00,
                    "carbohydrates": 30.00,
                    "fat": 10.00
                }
                """.formatted(UUID.randomUUID());

        String foodResponse = mockMvc.perform(post("/api/foods")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(foodRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String foodId = extractId(foodResponse);

        // Cream o masa pentru ziua curenta.
        LocalDate today = LocalDate.now();

        String mealRequest = """
                {
                    "mealType": "LUNCH",
                    "mealDate": "%s",
                    "note": "Test summary"
                }
                """.formatted(today);

        String mealResponse = mockMvc.perform(post("/api/meals")
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mealRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        String mealId = extractId(mealResponse);

        // Adaugam 150g din aliment.
        String itemRequest = """
                {
                    "foodId": %s,
                    "quantityGrams": 150.00
                }
                """.formatted(foodId);

        mockMvc.perform(post("/api/meals/" + mealId + "/items")
                        .header("Authorization", "Bearer " + user.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCalories").value(300.0))
                .andExpect(jsonPath("$.totalProtein").value(30.0))
                .andExpect(jsonPath("$.totalCarbohydrates").value(45.0))
                .andExpect(jsonPath("$.totalFat").value(15.0));

        // Verificam sumarul zilnic.
        mockMvc.perform(get("/api/nutrition/summary")
                        .header("Authorization", "Bearer " + user.token())
                        .param("date", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(today.toString()))

                // Calorii.
                .andExpect(jsonPath("$.consumedCalories").value(300.0))
                .andExpect(jsonPath("$.targetCalories").value(2000.0))
                .andExpect(jsonPath("$.remainingCalories").value(1700.0))
                .andExpect(jsonPath("$.caloriesProgressPercent").value(15.0))

                // Proteine.
                .andExpect(jsonPath("$.consumedProtein").value(30.0))
                .andExpect(jsonPath("$.targetProtein").value(100.0))
                .andExpect(jsonPath("$.remainingProtein").value(70.0))
                .andExpect(jsonPath("$.proteinProgressPercent").value(30.0))

                // Carbohidrati.
                .andExpect(jsonPath("$.consumedCarbohydrates").value(45.0))
                .andExpect(jsonPath("$.targetCarbohydrates").value(200.0))
                .andExpect(jsonPath("$.remainingCarbohydrates").value(155.0))
                .andExpect(jsonPath("$.carbohydratesProgressPercent").value(22.5))

                // Grasimi.
                .andExpect(jsonPath("$.consumedFat").value(15.0))
                .andExpect(jsonPath("$.targetFat").value(70.0))
                .andExpect(jsonPath("$.remainingFat").value(55.0))
                .andExpect(jsonPath("$.fatProgressPercent").value(21.4));

        // Fara parametrul date, endpoint-ul foloseste ziua curenta.
        mockMvc.perform(get("/api/nutrition/summary")
                        .header("Authorization", "Bearer " + user.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value(today.toString()))
                .andExpect(jsonPath("$.consumedCalories").value(300.0));
    }

    // NUTRITION HISTORY

    @Test
    void nutritionHistoryStoresGoalsAndIsolatesUsers() throws Exception {

        TestUser userA = registerAndLogin();
        TestUser userB = registerAndLogin();

        createProfile(userA);

        LocalDate today = LocalDate.now();

        // Generam primul obiectiv automat.
        mockMvc.perform(get("/api/nutrition/goals")
                        .header("Authorization", "Bearer " + userA.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("AUTOMATIC"));

        // Modificam obiectivele manual.
        String manualGoals = """
                {
                    "targetCalories": 2500.00,
                    "targetProtein": 160.00,
                    "targetCarbohydrates": 280.00,
                    "targetFat": 80.00
                }
                """;

        mockMvc.perform(put("/api/nutrition/goals")
                        .header("Authorization", "Bearer " + userA.token())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(manualGoals))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("MANUAL"));

        // Revenim la obiectivele automate.
        mockMvc.perform(post("/api/nutrition/goals/reset")
                        .header("Authorization", "Bearer " + userA.token()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.source").value("AUTOMATIC"));

        // Istoricul trebuie sa returneze ultima versiune
        // a obiectivelor din ziua respectiva.
        mockMvc.perform(get("/api/nutrition/history")
                        .header("Authorization", "Bearer " + userA.token())
                        .param("startDate", today.toString())
                        .param("endDate", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.startDate").value(today.toString()))
                .andExpect(jsonPath("$.endDate").value(today.toString()))
                .andExpect(jsonPath("$.days.length()").value(1))
                .andExpect(jsonPath("$.days[0].date").value(today.toString()))
                .andExpect(jsonPath("$.days[0].targetSource").value("AUTOMATIC"))
                .andExpect(jsonPath("$.days[0].targetCalories").value(3078.0))
                .andExpect(jsonPath("$.days[0].targetProtein").value(144.0))
                .andExpect(jsonPath("$.days[0].targetCarbohydrates").value(481.5))
                .andExpect(jsonPath("$.days[0].targetFat").value(64.0));

        // Utilizatorul B nu trebuie sa vada obiectivele utilizatorului A.
        mockMvc.perform(get("/api/nutrition/history")
                        .header("Authorization", "Bearer " + userB.token())
                        .param("startDate", today.toString())
                        .param("endDate", today.toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(1))
                .andExpect(jsonPath("$.days[0].consumedCalories").value(0))
                .andExpect(jsonPath("$.days[0].targetSource").doesNotExist());

        // Intervalul invers trebuie respins.
        mockMvc.perform(get("/api/nutrition/history")
                        .header("Authorization", "Bearer " + userA.token())
                        .param("startDate", today.toString())
                        .param("endDate", today.minusDays(1).toString()))
                .andExpect(status().isBadRequest());

        // Nu permitem intervale mai mari de 90 de zile.
        mockMvc.perform(get("/api/nutrition/history")
                        .header("Authorization", "Bearer " + userA.token())
                        .param("startDate", today.minusDays(90).toString())
                        .param("endDate", today.toString()))
                .andExpect(status().isBadRequest());
    }

}
