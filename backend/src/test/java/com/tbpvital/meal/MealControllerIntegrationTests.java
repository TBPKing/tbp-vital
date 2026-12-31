
package com.tbpvital.meal;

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
class MealControllerIntegrationTests {

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.tbpvital.user.VerificationEmailSender verificationEmailSender;


    @Autowired
    private MockMvc mockMvc;

    private String uniqueEmail() {
        return "meal-" + UUID.randomUUID() + "@tbpvital.com";
    }

    private String registerAndLogin() throws Exception {

        String email = uniqueEmail();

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

        Matcher matcher = Pattern
                .compile("\"accessToken\"\\s*:\\s*\"([^\"]+)\"")
                .matcher(response);

        if (!matcher.find()) {
            throw new IllegalStateException("Tokenul JWT nu a fost gasit");
        }

        return matcher.group(1);
    }

    private Long extractId(String response) {

        Matcher matcher = Pattern
                .compile("\"id\"\\s*:\\s*(\\d+)")
                .matcher(response);

        if (!matcher.find()) {
            throw new IllegalStateException("ID-ul nu a fost gasit");
        }

        return Long.valueOf(matcher.group(1));
    }

    @Test
    void mealCalculatesNutritionAndProtectsUserData() throws Exception {

        // 1. Cream doi utilizatori si obtinem tokenurile lor.

        String tokenA = registerAndLogin();
        String tokenB = registerAndLogin();

        // 2. Utilizatorul A creeaza un aliment.

        String foodRequest = """
                {
                    "name": "Piept de curcan test",
                    "calories": 135,
                    "protein": 29,
                    "carbohydrates": 0,
                    "fat": 1.5
                }
                """;

        String foodResponse = mockMvc.perform(post("/api/foods")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(foodRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long foodId = extractId(foodResponse);

        // 3. Utilizatorul A creeaza o masa.

        LocalDate date = LocalDate.now().minusDays(1);

        String mealRequest = """
                {
                    "mealType": "LUNCH",
                    "mealDate": "%s",
                    "note": "Test masa de pranz"
                }
                """.formatted(date);

        String mealResponse = mockMvc.perform(post("/api/meals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mealRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mealType").value("LUNCH"))
                .andExpect(jsonPath("$.note").value("Test masa de pranz"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long mealId = extractId(mealResponse);

        // 4. Utilizatorul A adauga 150g din aliment.

        String itemRequest = """
                {
                    "foodId": %d,
                    "quantityGrams": 150
                }
                """.formatted(foodId);

        mockMvc.perform(post("/api/meals/" + mealId + "/items")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantityGrams").value(150))
                .andExpect(jsonPath("$.items[0].calories").value(202.50))
                .andExpect(jsonPath("$.items[0].protein").value(43.50))
                .andExpect(jsonPath("$.items[0].carbohydrates").value(0.00))
                .andExpect(jsonPath("$.items[0].fat").value(2.25))
                .andExpect(jsonPath("$.totalCalories").value(202.50))
                .andExpect(jsonPath("$.totalProtein").value(43.50))
                .andExpect(jsonPath("$.totalCarbohydrates").value(0.00))
                .andExpect(jsonPath("$.totalFat").value(2.25));

        // 5. Utilizatorul B nu trebuie sa vada masa utilizatorului A.

        mockMvc.perform(get("/api/meals")
                        .param("date", date.toString())
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // 6. Utilizatorul B nu poate adauga alimente in masa lui A.

        mockMvc.perform(post("/api/meals/" + mealId + "/items")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemRequest))
                .andExpect(status().isNotFound());

        // 7. Utilizatorul B nu poate sterge masa lui A.

        mockMvc.perform(delete("/api/meals/" + mealId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 8. Utilizatorul A trebuie sa isi poata accesa in continuare masa.

        mockMvc.perform(get("/api/meals")
                        .param("date", date.toString())
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(mealId))
                .andExpect(jsonPath("$[0].totalCalories").value(202.50))
                .andExpect(jsonPath("$[0].totalProtein").value(43.50));
    }
}
