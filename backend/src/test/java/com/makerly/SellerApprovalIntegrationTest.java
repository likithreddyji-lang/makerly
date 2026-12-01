package com.makerly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.makerly.dto.auth.RegisterRequest;
import com.makerly.dto.seller.MakerStoryRequest;
import com.makerly.dto.seller.SellerApplicationRequest;
import com.makerly.dto.seller.SellerRejectRequest;
import com.makerly.entity.Role;
import com.makerly.entity.User;
import com.makerly.entity.UserStatus;
import com.makerly.repository.UserRepository;
import com.makerly.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SellerApprovalIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private String createAdminToken() {
        return userRepository.findByEmailIgnoreCase("admin-stage3@makerly.in")
                .map(jwtService::generateAccessToken)
                .orElseGet(() -> {
                    User admin = new User();
                    admin.setEmail("admin-stage3@makerly.in");
                    admin.setFullName("Admin User");
                    admin.setPasswordHash(passwordEncoder.encode("AdminPass123!"));
                    admin.setRole(Role.ADMIN);
                    admin.setStatus(UserStatus.ACTIVE);
                    return jwtService.generateAccessToken(userRepository.save(admin));
                });
    }

    @Test
    void sellerApprovalVerifiedBadgeAndMakerStoryFlow() throws Exception {
        // 1. Register user
        RegisterRequest reg = new RegisterRequest("Lakshmi Weaver", "lakshmi@example.com", "StrongPass123!", null);
        MvcResult regRes = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(reg)))
                .andExpect(status().isCreated())
                .andReturn();
        String userToken = objectMapper.readTree(regRes.getResponse().getContentAsString()).get("accessToken").asText();

        // 2. Declaration must be accepted
        SellerApplicationRequest badApp = new SellerApplicationRequest(
                "Pochampally Looms", "Pochampally", "Telangana", "Handloom", "Weaving ikat sarees", false);
        mockMvc.perform(post("/api/sellers/apply")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badApp)))
                .andExpect(status().isBadRequest());

        // 3. Valid application -> PENDING, verified=false
        SellerApplicationRequest app = new SellerApplicationRequest(
                "Pochampally Looms", "Pochampally", "Telangana", "Handloom", "Third-generation ikat weavers", true);
        MvcResult applyRes = mockMvc.perform(post("/api/sellers/apply")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(app)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.verified").value(false))
                .andReturn();

        Long sellerId = objectMapper.readTree(applyRes.getResponse().getContentAsString()).get("id").asLong();

        // Pending seller not publicly visible yet
        mockMvc.perform(get("/api/sellers/" + sellerId))
                .andExpect(status().isNotFound());

        // 4. Admin rejects first, then seller reapplies, then admin approves
        String adminToken = createAdminToken();
        mockMvc.perform(post("/api/admin/sellers/" + sellerId + "/reject")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new SellerRejectRequest("Need craft details"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.verified").value(false));

        mockMvc.perform(post("/api/sellers/apply")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(app)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"));

        mockMvc.perform(post("/api/admin/sellers/" + sellerId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.verified").value(true));

        // Refresh user token after role upgrade to SELLER
        User updatedUser = userRepository.findByEmailIgnoreCase("lakshmi@example.com").orElseThrow();
        String sellerToken = jwtService.generateAccessToken(updatedUser);

        // 5. Seller writes Maker Story
        MakerStoryRequest storyReq = new MakerStoryRequest(
                "https://res.cloudinary.com/demo/image/upload/sample.jpg",
                "Pochampally, Yadadri Bhuvanagiri, Telangana",
                "Our family has woven tie-and-dye ikat on pit looms for 60 years.",
                "Silk yarn is tied, dyed in natural indigo and madder, and hand-woven.");

        mockMvc.perform(put("/api/sellers/me/story")
                        .header("Authorization", "Bearer " + sellerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(storyReq)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.place").value("Pochampally, Yadadri Bhuvanagiri, Telangana"));

        // 6. Public GET story returns verified badge and story
        mockMvc.perform(get("/api/sellers/" + sellerId + "/story"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.verified").value(true))
                .andExpect(jsonPath("$.businessName").value("Pochampally Looms"))
                .andExpect(jsonPath("$.howMade").isNotEmpty());
    }
}
