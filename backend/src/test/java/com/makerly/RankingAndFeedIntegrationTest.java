package com.makerly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.makerly.entity.*;
import com.makerly.repository.CategoryRepository;
import com.makerly.repository.ProductRepository;
import com.makerly.repository.SellerProfileRepository;
import com.makerly.repository.UserRepository;
import com.makerly.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RankingAndFeedIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private SellerProfileRepository sellerRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private JdbcTemplate jdbcTemplate;
    @Autowired private JwtService jwtService;

    @Test
    void cursorPaginationEnforcesThirtyPercentNewProductsAndEngagementWorks() throws Exception {
        User buyer = new User();
        buyer.setEmail("buyer-s5@makerly.in");
        buyer.setFullName("Buyer S5");
        buyer.setPasswordHash("hash");
        buyer.setRole(Role.BUYER);
        buyer.setStatus(UserStatus.ACTIVE);
        buyer = userRepository.save(buyer);
        String buyerToken = jwtService.generateAccessToken(buyer);

        User sellerUser = new User();
        sellerUser.setEmail("seller-s5@makerly.in");
        sellerUser.setFullName("Seller S5");
        sellerUser.setPasswordHash("hash");
        sellerUser.setRole(Role.SELLER);
        sellerUser.setStatus(UserStatus.ACTIVE);
        sellerUser = userRepository.save(sellerUser);

        SellerProfile seller = new SellerProfile();
        seller.setUser(sellerUser);
        seller.setBusinessName("Kutch Crafts");
        seller.setCity("Bhuj");
        seller.setState("Gujarat");
        seller.setCraftType("Embroidery");
        seller.setDeclarationAccepted(true);
        seller.setStatus(SellerStatus.APPROVED);
        seller.setVerified(true);
        seller = sellerRepository.save(seller);

        Category cat = new Category();
        cat.setName("S5 Bamboo Craft");
        cat.setSlug("s5-bamboo-craft");
        cat = categoryRepository.save(cat);

        // Create 10 old products (30 days old) and 4 new products (1 day old) in this category
        Instant oldTime = Instant.now().minus(Duration.ofDays(30));
        for (int i = 0; i < 10; i++) {
            Product p = new Product();
            p.setSeller(seller);
            p.setCategory(cat);
            p.setTitle("Old Basket " + i);
            p.setDescription("Handwoven old bamboo basket #" + i);
            p.setPricePaise(45000 + i * 100L);
            p.setStock(5);
            p.setStatus(ProductStatus.LIVE);
            p.setReturnable(true);
            p.setReturnWindowDays(7);
            p = productRepository.save(p);
            jdbcTemplate.update("UPDATE products SET created_at = ? WHERE id = ?", Timestamp.from(oldTime), p.getId());
        }

        Long targetNewId = null;
        for (int i = 0; i < 4; i++) {
            Product p = new Product();
            p.setSeller(seller);
            p.setCategory(cat);
            p.setTitle("Fresh Kutch Mirror Basket " + i);
            p.setDescription("Newly crafted Kutch basket #" + i);
            p.setPricePaise(65000);
            p.setStock(8);
            p.setStatus(ProductStatus.LIVE);
            p.setReturnable(true);
            p.setReturnWindowDays(7);
            p = productRepository.save(p);
            if (i == 0) targetNewId = p.getId();
        }

        // Like, wishlist, and record a view on targetNewId
        mockMvc.perform(post("/api/products/" + targetNewId + "/like")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.liked").value(true))
                .andExpect(jsonPath("$.likeCount").value(1));

        mockMvc.perform(post("/api/products/" + targetNewId + "/wishlist")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.wishlisted").value(true));

        mockMvc.perform(post("/api/products/" + targetNewId + "/view"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.viewCount").value(1));

        // Page 1: limit=10 -> must contain at least 3 new products (30%)
        MvcResult page1 = mockMvc.perform(get("/api/feed")
                        .param("categoryId", cat.getId().toString())
                        .param("limit", "10")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasMore").value(true))
                .andExpect(jsonPath("$.nextCursor").isNotEmpty())
                .andReturn();

        JsonNode p1Json = objectMapper.readTree(page1.getResponse().getContentAsString());
        assertThat(p1Json.get("items").size()).isEqualTo(10);
        int p1NewCount = 0;
        Set<Long> seenIds = new HashSet<>();
        for (JsonNode item : p1Json.get("items")) {
            seenIds.add(item.get("id").asLong());
            if (item.get("newArrival").asBoolean()) p1NewCount++;
        }
        assertThat(p1NewCount).isGreaterThanOrEqualTo(3);

        // Page 2 using cursor -> remaining 4 products, zero duplicates
        String cursor = p1Json.get("nextCursor").asText();
        MvcResult page2 = mockMvc.perform(get("/api/feed")
                        .param("categoryId", cat.getId().toString())
                        .param("limit", "10")
                        .param("cursor", cursor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.hasMore").value(false))
                .andReturn();

        JsonNode p2Json = objectMapper.readTree(page2.getResponse().getContentAsString());
        assertThat(p2Json.get("items").size()).isEqualTo(4);
        for (JsonNode item : p2Json.get("items")) {
            assertThat(seenIds.add(item.get("id").asLong())).isTrue();
        }
        assertThat(seenIds).hasSize(14);

        // Search keyword
        mockMvc.perform(get("/api/products/search")
                        .param("q", "Mirror Basket"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(4));

        // Wishlist list
        mockMvc.perform(get("/api/wishlist")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }
}
