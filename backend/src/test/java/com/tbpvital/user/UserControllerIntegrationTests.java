
package com.tbpvital.user;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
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

    @Autowired
    private MockMvc mockMvc;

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
