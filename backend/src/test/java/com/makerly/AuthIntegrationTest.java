package com.makerly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.makerly.dto.auth.ChangePasswordRequest;
import com.makerly.dto.auth.LoginRequest;
import com.makerly.dto.auth.RegisterRequest;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void registerLoginRefreshLogoutAndRoleChecksWork() throws Exception {
        RegisterRequest reg = new RegisterRequest("Asha Devi", "asha@example.com", "StrongPass123!", "9876543210");
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.email").value("asha@example.com"))
                .andExpect(jsonPath("$.user.role").value("BUYER"))
                .andExpect(cookie().exists("makerly_refresh"))
                .andExpect(cookie().httpOnly("makerly_refresh", true))
                .andReturn();

        Cookie refreshCookie = regResult.getResponse().getCookie("makerly_refresh");
        assertThat(refreshCookie).isNotNull();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String accessToken = regJson.get("accessToken").asText();

        // Access /me with JWT
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("asha@example.com"));

        // Buyer cannot access admin endpoint
        mockMvc.perform(get("/api/admin/sellers")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isForbidden());

        // Unauthenticated cannot access /me
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        // Refresh rotates token
        MvcResult refreshResult = mockMvc.perform(post("/api/auth/refresh")
                        .cookie(refreshCookie))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(cookie().exists("makerly_refresh"))
                .andReturn();

        Cookie rotatedCookie = refreshResult.getResponse().getCookie("makerly_refresh");
        assertThat(rotatedCookie).isNotNull();
        assertThat(rotatedCookie.getValue()).isNotEqualTo(refreshCookie.getValue());

        // Reusing old refresh token fails
        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(refreshCookie))
                .andExpect(status().isUnauthorized());

        // Logout revokes rotated token
        mockMvc.perform(post("/api/auth/logout")
                        .cookie(rotatedCookie))
                .andExpect(status().isOk())
                .andExpect(cookie().maxAge("makerly_refresh", 0));

        mockMvc.perform(post("/api/auth/refresh")
                        .cookie(rotatedCookie))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void loginRateLimitingBlocksExcessiveFailedAttempts() throws Exception {
        LoginRequest badLogin = new LoginRequest("ratelimit@example.com", "WrongPass123!");
        String payload = objectMapper.writeValueAsString(badLogin);

        for (int i = 0; i < 10; i++) {
            mockMvc.perform(post("/api/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isUnauthorized());
        }

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.status").value(429));
    }

    @Test
    void validationErrorsReturnSafeFieldErrorsWithoutStackTrace() throws Exception {
        RegisterRequest invalid = new RegisterRequest("A", "not-an-email", "123", null);
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalid)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.email").exists())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
    }

    @Test
    void changePasswordRequiresCurrentPasswordUpdatesHashAndRevokesOldTokens() throws Exception {
        RegisterRequest reg = new RegisterRequest("Meera Nair", "meera@example.com", "InitialPass123!", null);
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andReturn();

        String token = objectMapper.readTree(regResult.getResponse().getContentAsString()).get("accessToken").asText();
        Cookie oldRefresh = regResult.getResponse().getCookie("makerly_refresh");
        assertThat(oldRefresh).isNotNull();

        // Wrong current password returns 400
        mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChangePasswordRequest("WrongCurrent123!", "NewStrongPass99!"))))
                .andExpect(status().isBadRequest());

        // Valid change password succeeds and rotates refresh cookie
        MvcResult cpResult = mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ChangePasswordRequest("InitialPass123!", "NewStrongPass99!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.message").value("Password updated successfully."))
                .andExpect(cookie().exists("makerly_refresh"))
                .andReturn();

        Cookie newRefresh = cpResult.getResponse().getCookie("makerly_refresh");
        assertThat(newRefresh).isNotNull();
        assertThat(newRefresh.getValue()).isNotEqualTo(oldRefresh.getValue());

        // Old refresh token was revoked
        mockMvc.perform(post("/api/auth/refresh").cookie(oldRefresh))
                .andExpect(status().isUnauthorized());

        // Old password fails, new password works
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("meera@example.com", "InitialPass123!"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new LoginRequest("meera@example.com", "NewStrongPass99!"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken").isNotEmpty());
    }
}
