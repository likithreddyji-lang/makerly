package com.makerly;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.makerly.dto.category.CreateCategoryRequest;
import com.makerly.dto.product.ProductMediaRequest;
import com.makerly.dto.product.ProductRemoveRequest;
import com.makerly.dto.product.ProductRequest;
import com.makerly.dto.upload.CloudinarySignRequest;
import com.makerly.entity.*;
import com.makerly.repository.SellerProfileRepository;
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

import java.time.Instant;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ProductCatalogIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private SellerProfileRepository sellerRepository;
    @Autowired private PasswordEncoder passwordEncoder;
    @Autowired private JwtService jwtService;

    private String tokenFor(String email, Role role) {
        User user = userRepository.findByEmailIgnoreCase(email).orElseGet(() -> {
            User u = new User();
            u.setEmail(email);
            u.setFullName(email);
            u.setPasswordHash(passwordEncoder.encode("StrongPass123!"));
            u.setRole(role);
            u.setStatus(UserStatus.ACTIVE);
            return userRepository.save(u);
        });
        if (role == Role.SELLER && sellerRepository.findByUserId(user.getId()).isEmpty()) {
            SellerProfile sp = new SellerProfile();
            sp.setUser(user);
            sp.setBusinessName("Craft " + email);
            sp.setCity("Jaipur");
            sp.setState("Rajasthan");
            sp.setCraftType("Pottery");
            sp.setDeclarationAccepted(true);
            sp.setDeclarationAcceptedAt(Instant.now());
            sp.setStatus(SellerStatus.APPROVED);
            sp.setVerified(true);
            sellerRepository.save(sp);
        }
        return jwtService.generateAccessToken(user);
    }

    @Test
    void categoryReturnRulesCloudinaryLimitsAndProductApprovalFlow() throws Exception {
        String adminToken = tokenFor("admin-s4@makerly.in", Role.ADMIN);
        String seller1Token = tokenFor("seller1-s4@makerly.in", Role.SELLER);
        String seller2Token = tokenFor("seller2-s4@makerly.in", Role.SELLER);

        // 1. Admin creates Food (non-returnable) and Pottery (returnable up to 10 days) categories
        MvcResult foodRes = mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCategoryRequest("Artisanal Pickles", "Homemade pickles", false, 0, 0))))
                .andExpect(status().isCreated())
                .andReturn();
        Long foodCatId = objectMapper.readTree(foodRes.getResponse().getContentAsString()).get("id").asLong();

        MvcResult potRes = mockMvc.perform(post("/api/admin/categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CreateCategoryRequest("Terracotta Vases", "Clay vases", true, 5, 10))))
                .andExpect(status().isCreated())
                .andReturn();
        Long potCatId = objectMapper.readTree(potRes.getResponse().getContentAsString()).get("id").asLong();

        // 2. Cloudinary upload signing checks
        mockMvc.perform(post("/api/uploads/sign")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CloudinarySignRequest("jpg", 1_000_000))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.signature").isNotEmpty());

        mockMvc.perform(post("/api/uploads/sign")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CloudinarySignRequest("gif", 500_000))))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/uploads/sign")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CloudinarySignRequest("png", 6 * 1024 * 1024))))
                .andExpect(status().isBadRequest());

        // 3. Return rule violations rejected
        ProductRequest badFood = new ProductRequest(
                foodCatId, "Mango Avakaya Pickle", "Traditional spicy mango pickle in cold-pressed sesame oil.",
                35000, 20, true, 5, "No returns", List.of());
        mockMvc.perform(post("/api/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badFood)))
                .andExpect(status().isBadRequest());

        ProductRequest badDays = new ProductRequest(
                potCatId, "Terracotta Flower Vase", "Hand-thrown unglazed terracotta vase from Rajasthan.",
                89900, 10, true, 20, "Unused only", List.of());
        mockMvc.perform(post("/api/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(badDays)))
                .andExpect(status().isBadRequest());

        // Video blocked in V1
        ProductRequest videoReq = new ProductRequest(
                potCatId, "Terracotta Flower Vase", "Hand-thrown unglazed terracotta vase from Rajasthan.",
                89900, 10, true, 7, "Unused only",
                List.of(new ProductMediaRequest(com.makerly.entity.MediaType.VIDEO, "https://cdn.example/v.mp4", "v1", 0)));
        mockMvc.perform(post("/api/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(videoReq)))
                .andExpect(status().isBadRequest());

        // 4. Valid product created as PENDING_REVIEW
        ProductRequest validProd = new ProductRequest(
                potCatId, "Handcrafted Terracotta Vase", "Hand-thrown terracotta vase with natural mineral slip.",
                89900, 12, true, 7, "Returnable if undamaged in original packaging.",
                List.of(new ProductMediaRequest(com.makerly.entity.MediaType.IMAGE, "https://res.cloudinary.com/demo/image/upload/vase.jpg", "vase1", 0)));

        MvcResult createRes = mockMvc.perform(post("/api/seller/products")
                        .header("Authorization", "Bearer " + seller1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validProd)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_REVIEW"))
                .andExpect(jsonPath("$.pricePaise").value(89900))
                .andReturn();
        Long productId = objectMapper.readTree(createRes.getResponse().getContentAsString()).get("id").asLong();

        // Hidden from public while PENDING_REVIEW
        mockMvc.perform(get("/api/products/" + productId))
                .andExpect(status().isNotFound());

        // Seller2 cannot edit Seller1's product
        mockMvc.perform(put("/api/seller/products/" + productId)
                        .header("Authorization", "Bearer " + seller2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validProd)))
                .andExpect(status().isForbidden());

        // 5. Admin approves to LIVE -> visible publicly
        mockMvc.perform(post("/api/admin/products/" + productId + "/approve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("LIVE"));

        mockMvc.perform(get("/api/products/" + productId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sellerVerified").value(true))
                .andExpect(jsonPath("$.returnWindowDays").value(7));

        // 6. Admin removes product
        mockMvc.perform(post("/api/admin/products/" + productId + "/remove")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ProductRemoveRequest("Policy violation"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REMOVED"));
    }
}
