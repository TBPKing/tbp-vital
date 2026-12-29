package com.tbpvital.food;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class FoodControllerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FoodRepository foodRepository;

    private String uniqueName() {
        return "FoodTest-" + UUID.randomUUID();
    }

    private Food createTestFood(String name) {
        return foodRepository.save(new Food(
                name,
                new BigDecimal("150"),
                new BigDecimal("25"),
                new BigDecimal("10"),
                new BigDecimal("5")
        ));
    }

    @Test
    void foodsCanBeCreatedAndRetrieved() throws Exception {

        String name = uniqueName();

        String request = """
                {
                    "name": "%s",
                    "calories": 165,
                    "protein": 31,
                    "carbohydrates": 0,
                    "fat": 3.6
                }
                """.formatted(name);

        String response = mockMvc.perform(post("/api/foods")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value(name))
                .andExpect(jsonPath("$.calories").value(165))
                .andExpect(jsonPath("$.protein").value(31))
                .andExpect(jsonPath("$.carbohydrates").value(0))
                .andExpect(jsonPath("$.fat").value(3.6))
                .andExpect(jsonPath("$.source").value("MANUAL"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\"id\"\\s*:\\s*(\\d+)")
                .matcher(response);

        if (!matcher.find()) {
            throw new IllegalStateException("ID-ul alimentului nu a fost gasit");
        }

        Long foodId = Long.valueOf(matcher.group(1));

        mockMvc.perform(get("/api/foods/" + foodId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(foodId))
                .andExpect(jsonPath("$.name").value(name));
    }

    @Test
    void foodsCanBeSearchedAndPaginated() throws Exception {

        String prefix = uniqueName();

        createTestFood(prefix + "-Banana");
        createTestFood(prefix + "-Apple");

        // Cautam alimentele dupa prefix si solicitam prima pagina.

        mockMvc.perform(get("/api/foods")
                        .param("search", prefix)
                        .param("page", "0")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.content[0].name")
                        .value(prefix + "-Apple"));

        // A doua pagina trebuie sa contina al doilea aliment.

        mockMvc.perform(get("/api/foods")
                        .param("search", prefix)
                        .param("page", "1")
                        .param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name")
                        .value(prefix + "-Banana"));
    }

    @Test
    void foodCanBeUpdatedAndDeleted() throws Exception {

        Food food = createTestFood(uniqueName());

        String updateRequest = """
                {
                    "name": "Aliment actualizat",
                    "calories": 200,
                    "protein": 30,
                    "carbohydrates": 15,
                    "fat": 4
                }
                """;

        // Actualizam alimentul.

        mockMvc.perform(put("/api/foods/" + food.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Aliment actualizat"))
                .andExpect(jsonPath("$.calories").value(200))
                .andExpect(jsonPath("$.protein").value(30))
                .andExpect(jsonPath("$.carbohydrates").value(15))
                .andExpect(jsonPath("$.fat").value(4));

        // Verificam ca modificarea a fost salvata.

        mockMvc.perform(get("/api/foods/" + food.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Aliment actualizat"));

        // Stergem alimentul.

        mockMvc.perform(delete("/api/foods/" + food.getId()))
                .andExpect(status().isNoContent());

        // Alimentul nu mai trebuie sa existe.

        mockMvc.perform(get("/api/foods/" + food.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidFoodDataIsRejected() throws Exception {

        String request = """
                {
                    "name": "",
                    "calories": -10,
                    "protein": 20,
                    "carbohydrates": 10,
                    "fat": 5
                }
                """;

        mockMvc.perform(post("/api/foods")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isBadRequest());
    }

    @Test
    void invalidPaginationParametersAreRejected() throws Exception {

        mockMvc.perform(get("/api/foods")
                        .param("page", "-1"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/foods")
                        .param("size", "101"))
                .andExpect(status().isBadRequest());

        mockMvc.perform(get("/api/foods")
                        .param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void missingFoodReturnsNotFound() throws Exception {

        mockMvc.perform(get("/api/foods/999999999"))
                .andExpect(status().isNotFound());
    }
}
