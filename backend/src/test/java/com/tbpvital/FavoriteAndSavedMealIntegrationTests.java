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
class FavoriteAndSavedMealIntegrationTests {

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.tbpvital.user.VerificationEmailSender verificationEmailSender;


    @Autowired
    private MockMvc mockMvc;

    private String registerAndLogin() throws Exception {

        String email = "favorite-" + UUID.randomUUID() + "@tbpvital.com";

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

    private Long createFood() throws Exception {

        String foodRequest = """
                {
                    "name": "Aliment test %s",
                    "calories": 135,
                    "protein": 29,
                    "carbohydrates": 0,
                    "fat": 1.5
                }
                """.formatted(UUID.randomUUID());

        String response = mockMvc.perform(post("/api/foods")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(foodRequest))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return extractId(response);
    }

    @Test
    void favoritesCanBeAddedListedAndRemovedWithoutDuplicates()
            throws Exception {

        String tokenA = registerAndLogin();
        String tokenB = registerAndLogin();

        Long foodId = createFood();

        // Utilizatorul A adauga alimentul la favorite.

        mockMvc.perform(post("/api/favorites/" + foodId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(foodId));

        // Adaugarea repetata nu trebuie sa creeze duplicate.

        mockMvc.perform(post("/api/favorites/" + foodId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isCreated());

        // Utilizatorul A trebuie sa vada un singur favorit.

        mockMvc.perform(get("/api/favorites")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(foodId));

        // Utilizatorul B nu trebuie sa vada favoritele utilizatorului A.

        mockMvc.perform(get("/api/favorites")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        // Utilizatorul A sterge favoritul.

        mockMvc.perform(delete("/api/favorites/" + foodId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/favorites")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void savedMealsCanBeCreatedReusedAndAreProtectedBetweenUsers()
            throws Exception {

        String tokenA = registerAndLogin();
        String tokenB = registerAndLogin();

        Long foodId = createFood();

        // Utilizatorul A creeaza o masa salvata.

        String savedMealRequest = """
                {
                    "name": "Pranz proteic test",
                    "mealType": "LUNCH",
                    "items": [
                        {
                            "foodId": %d,
                            "quantityGrams": 150
                        }
                    ]
                }
                """.formatted(foodId);

        String savedMealResponse = mockMvc.perform(post("/api/saved-meals")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(savedMealRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Pranz proteic test"))
                .andExpect(jsonPath("$.mealType").value("LUNCH"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].foodId").value(foodId))
                .andExpect(jsonPath("$.items[0].quantityGrams").value(150))
                .andExpect(jsonPath("$.items[0].calories").value(202.50))
                .andExpect(jsonPath("$.items[0].protein").value(43.50))
                .andExpect(jsonPath("$.totalCalories").value(202.50))
                .andExpect(jsonPath("$.totalProtein").value(43.50))
                .andExpect(jsonPath("$.totalCarbohydrates").value(0.00))
                .andExpect(jsonPath("$.totalFat").value(2.25))
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long savedMealId = extractId(savedMealResponse);

        // Utilizatorul A isi poate lista mesele salvate.

        mockMvc.perform(get("/api/saved-meals")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(savedMealId));

        // Utilizatorul A poate accesa masa salvata.

        mockMvc.perform(get("/api/saved-meals/" + savedMealId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedMealId))
                .andExpect(jsonPath("$.name").value("Pranz proteic test"));

        // Utilizatorul B nu poate vedea masa salvata a lui A.

        mockMvc.perform(get("/api/saved-meals/" + savedMealId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Utilizatorul B nu poate sterge masa salvata a lui A.

        mockMvc.perform(delete("/api/saved-meals/" + savedMealId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // Utilizatorul B nu poate adauga masa lui A in propriul jurnal.

        String diaryRequest = """
                {
                    "mealDate": "%s",
                    "note": "Test reutilizare"
                }
                """.formatted(LocalDate.now());

        mockMvc.perform(post("/api/saved-meals/" + savedMealId + "/add-to-diary")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(diaryRequest))
                .andExpect(status().isNotFound());

        // Utilizatorul A adauga masa salvata in jurnal.

        mockMvc.perform(post("/api/saved-meals/" + savedMealId + "/add-to-diary")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(diaryRequest))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.mealType").value("LUNCH"))
                .andExpect(jsonPath("$.note").value("Test reutilizare"))
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantityGrams").value(150))
                .andExpect(jsonPath("$.totalCalories").value(202.50))
                .andExpect(jsonPath("$.totalProtein").value(43.50));

        // Masa salvata trebuie sa existe in continuare.

        mockMvc.perform(get("/api/saved-meals/" + savedMealId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(savedMealId));

        // Utilizatorul A sterge masa salvata.

        mockMvc.perform(delete("/api/saved-meals/" + savedMealId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/saved-meals/" + savedMealId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());
    }
}
