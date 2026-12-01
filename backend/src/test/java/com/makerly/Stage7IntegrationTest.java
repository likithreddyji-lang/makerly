package com.makerly;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.makerly.dto.collection.CollectionRequest;
import com.makerly.dto.report.ReportRequest;
import com.makerly.dto.report.ReportResolveRequest;
import com.makerly.dto.review.ReviewRequest;
import com.makerly.entity.*;
import com.makerly.repository.*;
import com.makerly.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Stage7IntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private SellerProfileRepository sellerRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private ProductViewRepository viewRepository;
    @Autowired private ProductLikeRepository likeRepository;
    @Autowired private JwtService jwtService;

    @Test
    void reviewsReportsDashboardAndFestivalCollectionsWork() throws Exception {
        User admin = new User();
        admin.setEmail("admin-s7@makerly.in");
        admin.setFullName("Admin S7");
        admin.setPasswordHash("h");
        admin.setRole(Role.ADMIN);
        admin.setStatus(UserStatus.ACTIVE);
        admin = userRepository.save(admin);
        String adminToken = jwtService.generateAccessToken(admin);

        User buyer = new User();
        buyer.setEmail("buyer-s7@makerly.in");
        buyer.setFullName("Buyer S7");
        buyer.setPasswordHash("h");
        buyer.setRole(Role.BUYER);
        buyer.setStatus(UserStatus.ACTIVE);
        buyer = userRepository.save(buyer);
        String buyerToken = jwtService.generateAccessToken(buyer);

        User nonBuyer = new User();
        nonBuyer.setEmail("nonbuyer-s7@makerly.in");
        nonBuyer.setFullName("NonBuyer S7");
        nonBuyer.setPasswordHash("h");
        nonBuyer.setRole(Role.BUYER);
        nonBuyer.setStatus(UserStatus.ACTIVE);
        nonBuyer = userRepository.save(nonBuyer);
        String nonBuyerToken = jwtService.generateAccessToken(nonBuyer);

        User sellerUser = new User();
        sellerUser.setEmail("seller-s7@makerly.in");
        sellerUser.setFullName("Seller S7");
        sellerUser.setPasswordHash("h");
        sellerUser.setRole(Role.SELLER);
        sellerUser.setStatus(UserStatus.ACTIVE);
        sellerUser = userRepository.save(sellerUser);
        String sellerToken = jwtService.generateAccessToken(sellerUser);

        SellerProfile seller = new SellerProfile();
        seller.setUser(sellerUser);
        seller.setBusinessName("Madhubani Studio");
        seller.setCity("Madhubani");
        seller.setState("Bihar");
        seller.setCraftType("Painting");
        seller.setDeclarationAccepted(true);
        seller.setStatus(SellerStatus.APPROVED);
        seller.setVerified(true);
        seller = sellerRepository.save(seller);

        Category cat = new Category();
        cat.setName("S7 Folk Art");
        cat.setSlug("s7-folk-art");
        cat = categoryRepository.save(cat);

        Product product = new Product();
        product.setSeller(seller);
        product.setCategory(cat);
        product.setTitle("Hand-painted Madhubani Diya Set");
        product.setDescription("Terracotta diyas painted in traditional Mithila motifs.");
        product.setPricePaise(55_000L);
        product.setStock(10);
        product.setStatus(ProductStatus.LIVE);
        product.setReturnable(true);
        product.setReturnWindowDays(7);
        product = productRepository.save(product);

        // Create view, like, and DELIVERED order for buyer
        ProductView pv = new ProductView();
        pv.setProduct(product);
        viewRepository.save(pv);

        ProductLike pl = new ProductLike();
        pl.setProduct(product);
        pl.setUser(buyer);
        likeRepository.save(pl);

        Order order = new Order();
        order.setOrderNumber("MKL-S7-0001");
        order.setBuyer(buyer);
        order.setStatus(OrderStatus.DELIVERED);
        order.setShippingName("Buyer S7");
        order.setShippingPhone("9876543210");
        order.setShippingAddressLine1("10 Park Street");
        order.setShippingCity("Patna");
        order.setShippingState("Bihar");
        order.setShippingPincode("800001");
        order.setSubtotalPaise(110_000L);
        order.setShippingPaise(0L);
        order.setTotalPaise(110_000L);

        OrderItem oi = new OrderItem();
        oi.setOrder(order);
        oi.setProduct(product);
        oi.setSeller(seller);
        oi.setProductTitleSnapshot(product.getTitle());
        oi.setUnitPricePaise(55_000L);
        oi.setQuantity(2);
        oi.setLineTotalPaise(110_000L);
        oi.setReturnableSnapshot(true);
        oi.setReturnWindowDaysSnapshot(7);
        order.getItems().add(oi);
        orderRepository.save(order);

        // 1. Non-buyer cannot review -> 403
        mockMvc.perform(post("/api/products/" + product.getId() + "/reviews")
                        .header("Authorization", "Bearer " + nonBuyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest(5, "Nice"))))
                .andExpect(status().isForbidden());

        // Delivered buyer can review -> 201
        mockMvc.perform(post("/api/products/" + product.getId() + "/reviews")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReviewRequest(5, "Beautiful handmade diyas!"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rating").value(5));

        mockMvc.perform(get("/api/products/" + product.getId() + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.averageRating").value(5.0))
                .andExpect(jsonPath("$.totalReviews").value(1));

        // 2. Seller dashboard stats
        mockMvc.perform(get("/api/seller/dashboard")
                        .header("Authorization", "Bearer " + sellerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalViews").value(1))
                .andExpect(jsonPath("$.totalLikes").value(1))
                .andExpect(jsonPath("$.totalOrders").value(1))
                .andExpect(jsonPath("$.totalRevenuePaise").value(110000))
                .andExpect(jsonPath("$.products[0].averageRating").value(5.0));

        // 3. Festival collections (active vs future)
        Instant now = Instant.now();
        mockMvc.perform(post("/api/admin/collections")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CollectionRequest(
                                "Diwali Craft Mela", "Festive handmade decor", null,
                                now.minus(Duration.ofDays(1)), now.plus(Duration.ofDays(7)),
                                true, List.of(product.getId())))))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/admin/collections")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CollectionRequest(
                                "Future Pongal Fair", "Upcoming collection", null,
                                now.plus(Duration.ofDays(5)), now.plus(Duration.ofDays(10)),
                                true, List.of(product.getId())))))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/collections/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Diwali Craft Mela"));

        // 4. Report + admin resolve
        MvcResult repRes = mockMvc.perform(post("/api/products/" + product.getId() + "/report")
                        .header("Authorization", "Bearer " + nonBuyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ReportRequest("Misleading photo"))))
                .andExpect(status().isCreated())
                .andReturn();
        Long reportId = objectMapper.readTree(repRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/admin/reports")
                        .param("status", "OPEN")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(post("/api/admin/reports/" + reportId + "/resolve")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new ReportResolveRequest(ReportStatus.DISMISSED, "Verified authentic craft", false))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DISMISSED"));
    }
}
