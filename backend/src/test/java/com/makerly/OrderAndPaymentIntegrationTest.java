package com.makerly;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.makerly.dto.cart.CartItemRequest;
import com.makerly.dto.order.CheckoutRequest;
import com.makerly.dto.order.PaymentVerifyRequest;
import com.makerly.entity.*;
import com.makerly.repository.*;
import com.makerly.security.JwtService;
import com.makerly.service.RazorpayGateway;
import com.makerly.service.RazorpaySignatureVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class OrderAndPaymentIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private SellerProfileRepository sellerRepository;
    @Autowired private CategoryRepository categoryRepository;
    @Autowired private ProductRepository productRepository;
    @Autowired private OrderRepository orderRepository;
    @Autowired private JwtService jwtService;

    @MockitoBean
    private RazorpayGateway razorpayGateway;

    @Test
    void cartCheckoutGiftModeAndPaymentVerificationWork() throws Exception {
        User buyer = new User();
        buyer.setEmail("buyer-s6@makerly.in");
        buyer.setFullName("Buyer S6");
        buyer.setPasswordHash("hash");
        buyer.setRole(Role.BUYER);
        buyer.setStatus(UserStatus.ACTIVE);
        buyer = userRepository.save(buyer);
        String buyerToken = jwtService.generateAccessToken(buyer);

        User sellerUser = new User();
        sellerUser.setEmail("seller-s6@makerly.in");
        sellerUser.setFullName("Seller S6");
        sellerUser.setPasswordHash("hash");
        sellerUser.setRole(Role.SELLER);
        sellerUser.setStatus(UserStatus.ACTIVE);
        sellerUser = userRepository.save(sellerUser);

        SellerProfile seller = new SellerProfile();
        seller.setUser(sellerUser);
        seller.setBusinessName("Kondapalli Toys");
        seller.setCity("Kondapalli");
        seller.setState("Andhra Pradesh");
        seller.setCraftType("Woodcraft");
        seller.setDeclarationAccepted(true);
        seller.setStatus(SellerStatus.APPROVED);
        seller.setVerified(true);
        seller = sellerRepository.save(seller);

        Category cat = new Category();
        cat.setName("S6 Wooden Toys");
        cat.setSlug("s6-wooden-toys");
        cat = categoryRepository.save(cat);

        Product product = new Product();
        product.setSeller(seller);
        product.setCategory(cat);
        product.setTitle("Kondapalli Dancing Doll");
        product.setDescription("Hand-carved softwood toy painted with natural dyes.");
        product.setPricePaise(40_000L); // Rs 400
        product.setStock(5);
        product.setStatus(ProductStatus.LIVE);
        product.setReturnable(true);
        product.setReturnWindowDays(7);
        product = productRepository.save(product);

        // Add 2 items -> subtotal 80000 + shipping 4900 = 84900 paise
        mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CartItemRequest(product.getId(), 2))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.subtotalPaise").value(80000))
                .andExpect(jsonPath("$.shippingPaise").value(4900))
                .andExpect(jsonPath("$.totalPaise").value(84900));

        // 1. Checkout with bad signature test
        when(razorpayGateway.createOrder(anyLong(), anyString(), anyString()))
                .thenReturn("order_rzp_fail_1", "order_rzp_ok_2");

        CheckoutRequest checkoutReq = new CheckoutRequest(
                "Ravi Kumar", "9876543210", "12 MG Road", null, "Vijayawada", "Andhra Pradesh", "520001",
                true, "Happy Birthday!");

        MvcResult co1 = mockMvc.perform(post("/api/orders/checkout")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amountPaise").value(84900))
                .andExpect(jsonPath("$.order.isGift").value(true))
                .andReturn();
        Long failOrderId = objectMapper.readTree(co1.getResponse().getContentAsString()).get("order").get("id").asLong();

        // Invalid payment signature -> 400, order marked PAYMENT_FAILED, stock still 5
        mockMvc.perform(post("/api/payments/verify")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PaymentVerifyRequest("order_rzp_fail_1", "pay_123", "tampered_signature"))))
                .andExpect(status().isBadRequest());

        Order failedOrder = orderRepository.findById(failOrderId).orElseThrow();
        assertThat(failedOrder.getStatus()).isEqualTo(OrderStatus.PAYMENT_FAILED);
        assertThat(productRepository.findById(product.getId()).orElseThrow().getStock()).isEqualTo(5);

        // 2. Second checkout + valid signature -> PAID, stock decremented to 3, cart cleared
        MvcResult co2 = mockMvc.perform(post("/api/orders/checkout")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(checkoutReq)))
                .andExpect(status().isCreated())
                .andReturn();
        Long okOrderId = objectMapper.readTree(co2.getResponse().getContentAsString()).get("order").get("id").asLong();

        String validSig = RazorpaySignatureVerifier.hmacSha256Hex("order_rzp_ok_2|pay_ok_2", "rzp_test_secret123");
        mockMvc.perform(post("/api/payments/verify")
                        .header("Authorization", "Bearer " + buyerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new PaymentVerifyRequest("order_rzp_ok_2", "pay_ok_2", validSig))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));

        assertThat(productRepository.findById(product.getId()).orElseThrow().getStock()).isEqualTo(3);

        // Cart is cleared after paid order
        mockMvc.perform(get("/api/cart").header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0));

        // Gift mode packing slip hides prices
        mockMvc.perform(get("/api/orders/" + okOrderId + "/packing-slip")
                        .header("Authorization", "Bearer " + buyerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.isGift").value(true))
                .andExpect(jsonPath("$.giftMessage").value("Happy Birthday!"))
                .andExpect(jsonPath("$.totalPaise").doesNotExist())
                .andExpect(jsonPath("$.items[0].unitPricePaise").doesNotExist());

        // Webhook with invalid signature rejected
        String webhookBody = "{\"event\":\"payment.captured\",\"payload\":{\"payment\":{\"entity\":{\"id\":\"pay_wh\",\"order_id\":\"order_rzp_ok_2\"}}}}";
        mockMvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", "bad_sig")
                        .content(webhookBody))
                .andExpect(status().isBadRequest());

        String validWhSig = RazorpaySignatureVerifier.hmacSha256Hex(webhookBody, "rzp_webhook_secret123");
        mockMvc.perform(post("/api/payments/webhook")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Razorpay-Signature", validWhSig)
                        .content(webhookBody))
                .andExpect(status().isOk());
    }
}
