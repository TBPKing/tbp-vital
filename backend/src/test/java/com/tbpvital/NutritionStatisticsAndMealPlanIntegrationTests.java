package com.tbpvital;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class NutritionStatisticsAndMealPlanIntegrationTests {

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.tbpvital.user.VerificationEmailSender verificationEmailSender;


    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String registerAndLogin() throws Exception {
        String email = "stats-plan-" + UUID.randomUUID() + "@test.com";
        String password = "TestPassword123!";

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", email, "password", password, "displayName", "User-" + UUID.randomUUID()))))
                .andExpect(status().is2xxSuccessful());

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                java.util.Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("accessToken").asText();
    }

    private long createFood(String token) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/foods")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Test Chicken",
                                  "calories": 165,
                                  "protein": 31,
                                  "carbohydrates": 0,
                                  "fat": 3.6
                                }
                                """))
                .andExpect(status().is2xxSuccessful())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    private long createSavedMeal(String token, long foodId) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/saved-meals")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Test lunch",
                                  "mealType": "LUNCH",
                                  "items": [
                                    {
                                      "foodId": %d,
                                      "quantityGrams": 200
                                    }
                                  ]
                                }
                                """.formatted(foodId)))
                .andExpect(status().isCreated())
                .andReturn();

        return objectMapper.readTree(result.getResponse().getContentAsString())
                .get("id").asLong();
    }

    @Test
    void nutritionStatisticsReturnExpectedStructureAndTrackedFood() throws Exception {
        String token = registerAndLogin();
        long foodId = createFood(token);
        long savedMealId = createSavedMeal(token, foodId);

        mockMvc.perform(post("/api/saved-meals/" + savedMealId + "/add-to-diary")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "mealDate": "%s",
                                  "note": "Statistics integration test"
                                }
                                """.formatted(LocalDate.now())))
                .andExpect(status().is2xxSuccessful());

        mockMvc.perform(get("/api/nutrition/statistics")
                        .param("days", "7")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalDays").value(7))
                .andExpect(jsonPath("$.trackedDays").value(1))
                .andExpect(jsonPath("$.averageCalories").isNumber())
                .andExpect(jsonPath("$.averageProtein").isNumber())
                .andExpect(jsonPath("$.averageCarbohydrates").isNumber())
                .andExpect(jsonPath("$.averageFat").isNumber())
                .andExpect(jsonPath("$.topFoods").isArray())
                .andExpect(jsonPath("$.dailyData").isArray());
    }

    @Test
    void mealPlansCanBeCreatedListedConsumedAndCannotBeConsumedTwice() throws Exception {
        String token = registerAndLogin();
        long foodId = createFood(token);
        long savedMealId = createSavedMeal(token, foodId);

        MvcResult createResult = mockMvc.perform(post("/api/meal-plans")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "savedMealId": %d,
                                  "plannedDate": "%s"
                                }
                                """.formatted(savedMealId, LocalDate.now())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.savedMeal.id").value(savedMealId))
                .andReturn();

        long planId = objectMapper.readTree(
                createResult.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/meal-plans")
                        .header("Authorization", "Bearer " + token)
                        .param("startDate", LocalDate.now().toString())
                        .param("endDate", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(planId));

        mockMvc.perform(post("/api/meal-plans/" + planId + "/consume")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().is2xxSuccessful());

        mockMvc.perform(get("/api/meal-plans")
                        .header("Authorization", "Bearer " + token)
                        .param("startDate", LocalDate.now().toString())
                        .param("endDate", LocalDate.now().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].consumedAt").isNotEmpty())
                .andExpect(jsonPath("$[0].diaryMealId").isNumber());

        mockMvc.perform(post("/api/meal-plans/" + planId + "/consume")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().is4xxClientError());
    }

    @Test
    void mealPlansAreIsolatedBetweenUsersAndCanBeDeleted() throws Exception {
        String ownerToken = registerAndLogin();
        String otherToken = registerAndLogin();

        long foodId = createFood(ownerToken);
        long savedMealId = createSavedMeal(ownerToken, foodId);

        MvcResult result = mockMvc.perform(post("/api/meal-plans")
                        .header("Authorization", "Bearer " + ownerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "savedMealId": %d,
                                  "plannedDate": "%s"
                                }
                                """.formatted(savedMealId, LocalDate.now().plusDays(2))))
                .andExpect(status().isCreated())
                .andReturn();

        long planId = objectMapper.readTree(
                result.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(delete("/api/meal-plans/" + planId)
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().is4xxClientError());

        mockMvc.perform(delete("/api/meal-plans/" + planId)
                        .header("Authorization", "Bearer " + ownerToken))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/meal-plans")
                        .header("Authorization", "Bearer " + ownerToken)
                        .param("startDate", LocalDate.now().plusDays(2).toString())
                        .param("endDate", LocalDate.now().plusDays(2).toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }
}
