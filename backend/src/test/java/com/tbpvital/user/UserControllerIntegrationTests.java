
package com.tbpvital.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerIntegrationTests {

    @org.springframework.test.context.bean.override.mockito.MockitoBean
    private com.tbpvital.user.VerificationEmailSender verificationEmailSender;


    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private String registerAndLogin(String email) throws Exception {

        String registerRequest = """
                {
                    "email": "%s",
                    "password": "Test12345!",
                    "displayName": "%s"
                }
                """.formatted(email, email.substring(0, email.indexOf('@')));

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
    void accountDeletionRequiresCorrectPasswordAndRemovesPersonalData() throws Exception {
        String displayName = "Delete-" + UUID.randomUUID().toString().replace("-", "").substring(0, 10);
        String email = displayName.toLowerCase() + "@tbpvital.com";
        String token = registerAndLogin(email);
        Long userId = jdbcTemplate.queryForObject(
                "SELECT id FROM users WHERE email = ?", Long.class, email
        );

        // Populate representative user-owned data to verify database cascades.
        jdbcTemplate.update("""
                INSERT INTO user_profiles (
                    activity_level, birth_date, fitness_goal, height_cm, sex, weight_kg, user_id
                ) VALUES ('MODERATE', DATE '2000-01-01', 'GAIN_MUSCLE', 187, 'MALE', 86, ?)
                """, userId);
        jdbcTemplate.update("""
                INSERT INTO nutrition_goals (
                    source, target_calories, target_carbohydrates, target_fat,
                    target_protein, updated_at, user_id
                ) VALUES ('AUTOMATIC', 3000, 400, 80, 150, CURRENT_TIMESTAMP, ?)
                """, userId);
        jdbcTemplate.update("""
                INSERT INTO nutrition_goal_history (
                    user_id, target_calories, target_protein, target_carbohydrates,
                    target_fat, source, effective_at
                ) VALUES (?, 3000, 150, 400, 80, 'AUTOMATIC', CURRENT_TIMESTAMP)
                """, userId);
        jdbcTemplate.update("""
                INSERT INTO weight_entries (created_at, measurement_date, weight_kg, user_id)
                VALUES (CURRENT_TIMESTAMP, CURRENT_DATE, 86, ?)
                """, userId);
        jdbcTemplate.update("""
                INSERT INTO user_profile_photos (user_id, image_data, content_type)
                VALUES (?, decode('89504E470D0A1A0A', 'hex'), 'image/png')
                """, userId);

        Long foodId = jdbcTemplate.queryForObject("""
                INSERT INTO foods (calories, carbohydrates, fat, name, protein)
                VALUES (100, 10, 2, ?, 5)
                RETURNING id
                """, Long.class, "Account deletion test food " + UUID.randomUUID());
        Long mealId = jdbcTemplate.queryForObject("""
                INSERT INTO meals (created_at, meal_date, meal_type, user_id)
                VALUES (CURRENT_TIMESTAMP, CURRENT_DATE, 'BREAKFAST', ?)
                RETURNING id
                """, Long.class, userId);
        jdbcTemplate.update("""
                INSERT INTO meal_items (
                    calories_per100g, carbohydrates_per100g, fat_per100g,
                    protein_per100g, quantity_grams, food_id, meal_id
                ) VALUES (100, 10, 2, 5, 150, ?, ?)
                """, foodId, mealId);
        Long savedMealId = jdbcTemplate.queryForObject("""
                INSERT INTO saved_meals (user_id, name, meal_type, created_at)
                VALUES (?, 'Test saved meal', 'BREAKFAST', CURRENT_TIMESTAMP)
                RETURNING id
                """, Long.class, userId);
        jdbcTemplate.update("""
                INSERT INTO saved_meal_items (
                    saved_meal_id, food_id, food_name, quantity_grams,
                    calories_per100g, protein_per100g, carbohydrates_per100g, fat_per100g
                ) VALUES (?, ?, 'Test food', 150, 100, 5, 10, 2)
                """, savedMealId, foodId);
        jdbcTemplate.update("""
                INSERT INTO user_favorite_foods (user_id, food_id, created_at)
                VALUES (?, ?, CURRENT_TIMESTAMP)
                """, userId, foodId);
        jdbcTemplate.update("""
                INSERT INTO meal_plans (user_id, saved_meal_id, planned_date)
                VALUES (?, ?, CURRENT_DATE)
                """, userId, savedMealId);

        mockMvc.perform(delete("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"WrongPassword!\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("incorecta")));
        org.junit.jupiter.api.Assertions.assertEquals(1,
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM users WHERE id = ?", Integer.class, userId));

        mockMvc.perform(delete("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"password\":\"Test12345!\"}"))
                .andExpect(status().isNoContent());

        assertNoRows("users", "id", userId);
        assertNoRows("user_profiles", "user_id", userId);
        assertNoRows("nutrition_goals", "user_id", userId);
        assertNoRows("nutrition_goal_history", "user_id", userId);
        assertNoRows("weight_entries", "user_id", userId);
        assertNoRows("user_profile_photos", "user_id", userId);
        assertNoRows("meals", "user_id", userId);
        assertNoRows("meal_items", "meal_id", mealId);
        assertNoRows("saved_meals", "user_id", userId);
        assertNoRows("saved_meal_items", "saved_meal_id", savedMealId);
        assertNoRows("user_favorite_foods", "user_id", userId);
        assertNoRows("meal_plans", "user_id", userId);
        assertNoRows("email_verification_tokens", "user_id", userId);

        // Shared food-catalog entries are not owned by an account and must remain.
        org.junit.jupiter.api.Assertions.assertEquals(1,
                jdbcTemplate.queryForObject("SELECT COUNT(*) FROM foods WHERE id = ?", Integer.class, foodId));

        mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        // The email and display name are available again after account deletion.
        String recreateRequest = """
                {"email":"%s","password":"Test12345!","displayName":"%s"}
                """.formatted(email, displayName);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recreateRequest))
                .andExpect(status().isCreated());
    }

    private void assertNoRows(String table, String column, Long id) {
        org.junit.jupiter.api.Assertions.assertEquals(0,
                jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM " + table + " WHERE " + column + " = ?",
                        Integer.class,
                        id
                ), table + " should be deleted with the account");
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
                .andExpect(jsonPath("$.displayName").value(email.substring(0, email.indexOf('@'))))
                .andExpect(jsonPath("$.hasProfilePhoto").value(false))
                .andExpect(jsonPath("$.createdAt").isNotEmpty());
    }

    @Test
    void currentUserCanUpdateDisplayName() throws Exception {

        String email = "rename-" + UUID.randomUUID() + "@tbpvital.com";
        String token = registerAndLogin(email);

        // Numele este unic pentru fiecare rulare a testului.
        String newDisplayName = "NumeNou"
                + UUID.randomUUID().toString().replace("-", "").substring(0, 8);

        String request = """
                {
                    "displayName": "%s"
                }
                """.formatted(newDisplayName);

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(request))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value(newDisplayName));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value(newDisplayName));
    }

    @Test
    void usernameAvailabilityIsCaseInsensitiveAndAllowsCurrentUsername() throws Exception {

        String email = "available-" + UUID.randomUUID() + "@tbpvital.com";
        String token = registerAndLogin(email);
        String currentName = email.substring(0, email.indexOf('@'));

        mockMvc.perform(get("/api/users/me/username-availability")
                        .param("username", currentName.toUpperCase())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true));

        String otherToken = registerAndLogin("other-" + UUID.randomUUID() + "@tbpvital.com");

        mockMvc.perform(get("/api/users/me/username-availability")
                        .param("username", currentName.toUpperCase())
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void updatingUsernameToOneAlreadyUsedReturns409() throws Exception {

        String emailOne = "rename-a-" + UUID.randomUUID() + "@tbpvital.com";
        String emailTwo = "rename-b-" + UUID.randomUUID() + "@tbpvital.com";

        String tokenOne = registerAndLogin(emailOne);
        String tokenTwo = registerAndLogin(emailTwo);

        String occupiedName = emailTwo.substring(0, emailTwo.indexOf('@'));

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + tokenOne)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"" + occupiedName + "\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + tokenOne))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.displayName").value(
                        emailOne.substring(0, emailOne.indexOf('@'))
                ));
    }

    @Test
    void blankDisplayNameIsRejected() throws Exception {

        String email = "blank-" + UUID.randomUUID() + "@tbpvital.com";
        String token = registerAndLogin(email);

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void currentUserCanUploadReadAndDeleteProfilePhoto() throws Exception {

        String email = "photo-" + UUID.randomUUID() + "@tbpvital.com";
        String token = registerAndLogin(email);

        byte[] photoBytes = new byte[] {
                (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0x01, 0x02, 0x03,
                0x04, 0x05, 0x06, 0x07, 0x08, 0x09
        };

        MockMultipartFile photo = new MockMultipartFile(
                "file", "avatar.jpg", "image/jpeg", photoBytes
        );

        mockMvc.perform(multipart("/api/users/me/photo")
                        .file(photo)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfilePhoto").value(true));

        mockMvc.perform(get("/api/users/me/photo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(photoBytes));

        String otherToken = registerAndLogin(
                "other-photo-" + UUID.randomUUID() + "@tbpvital.com"
        );

        mockMvc.perform(get("/api/users/me/photo")
                        .header("Authorization", "Bearer " + otherToken))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/users/me/photo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasProfilePhoto").value(false));

        mockMvc.perform(get("/api/users/me/photo")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());
    }

    @Test
    void profilePhotoRejectsUnsupportedContentType() throws Exception {

        String email = "bad-photo-" + UUID.randomUUID() + "@tbpvital.com";
        String token = registerAndLogin(email);

        MockMultipartFile photo = new MockMultipartFile(
                "file", "avatar.txt", "text/plain", "not an image".getBytes()
        );

        mockMvc.perform(multipart("/api/users/me/photo")
                        .file(photo)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void profilePhotoRejectsInvalidImageBytes() throws Exception {

        String email = "invalid-image-" + UUID.randomUUID() + "@tbpvital.com";
        String token = registerAndLogin(email);

        MockMultipartFile photo = new MockMultipartFile(
                "file", "avatar.jpg", "image/jpeg", "not really a jpeg".getBytes()
        );

        mockMvc.perform(multipart("/api/users/me/photo")
                        .file(photo)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isUnsupportedMediaType());
    }

    @Test
    void profilePhotoLargerThanFiveMegabytesIsRejected() throws Exception {

        String email = "large-photo-" + UUID.randomUUID() + "@tbpvital.com";
        String token = registerAndLogin(email);

        byte[] imageBytes = new byte[5 * 1024 * 1024 + 1];

        imageBytes[0] = (byte) 0xFF;
        imageBytes[1] = (byte) 0xD8;
        imageBytes[2] = (byte) 0xFF;

        MockMultipartFile photo = new MockMultipartFile(
                "file", "large.jpg", "image/jpeg", imageBytes
        );

        mockMvc.perform(multipart("/api/users/me/photo")
                        .file(photo)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isPayloadTooLarge());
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
                .andExpect(jsonPath("$.email").value(
                        org.hamcrest.Matchers.not(emailA)
                ));
    }
}
