package com.tbpvital.food;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class FoodBarcodeIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private FoodRepository foodRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void foodCanBeFoundByBarcode() throws Exception {

        String barcode = UUID.randomUUID()
                .toString()
                .replace("-", "")
                .substring(0, 13);

        Food food = foodRepository.save(new Food(
                "Aliment barcode test",
                new BigDecimal("150"),
                new BigDecimal("20"),
                new BigDecimal("10"),
                new BigDecimal("5")
        ));

        jdbcTemplate.update(
                "UPDATE foods SET barcode = ? WHERE id = ?",
                barcode,
                food.getId()
        );

        mockMvc.perform(get("/api/foods/barcode/" + barcode))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(food.getId()))
                .andExpect(jsonPath("$.name").value("Aliment barcode test"))
                .andExpect(jsonPath("$.barcode").value(barcode));
    }

    @Test
    void missingBarcodeReturnsNotFound() throws Exception {

        mockMvc.perform(get("/api/foods/barcode/9999999999999"))
                .andExpect(status().isNotFound());
    }
}
