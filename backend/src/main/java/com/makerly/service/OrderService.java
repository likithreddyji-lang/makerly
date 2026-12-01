package com.makerly.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.makerly.config.AppProperties;
import com.makerly.dto.order.*;
import com.makerly.entity.*;
import com.makerly.event.OrderStatusChangedEvent;
import com.makerly.exception.BadRequestException;
import com.makerly.exception.ForbiddenException;
import com.makerly.exception.ResourceNotFoundException;
import com.makerly.repository.*;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class OrderService {

    private final CartItemRepository cartRepo;
    private final OrderRepository orderRepo;
    private final PaymentRepository paymentRepo;
    private final ProductRepository productRepo;
    private final UserRepository userRepo;
    private final RazorpayGateway razorpayGateway;
    private final RazorpaySignatureVerifier signatureVerifier;
    private final AppProperties properties;
    private final ObjectMapper objectMapper;
    private final ApplicationEventPublisher eventPublisher;

    public OrderService(CartItemRepository cartRepo,
                        OrderRepository orderRepo,
                        PaymentRepository paymentRepo,
                        ProductRepository productRepo,
                        UserRepository userRepo,
                        RazorpayGateway razorpayGateway,
                        RazorpaySignatureVerifier signatureVerifier,
                        AppProperties properties,
                        ObjectMapper objectMapper,
                        ApplicationEventPublisher eventPublisher) {
        this.cartRepo = cartRepo;
        this.orderRepo = orderRepo;
        this.paymentRepo = paymentRepo;
        this.productRepo = productRepo;
        this.userRepo = userRepo;
        this.razorpayGateway = razorpayGateway;
        this.signatureVerifier = signatureVerifier;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public CheckoutResponse checkout(Long userId, CheckoutRequest req) {
        List<CartItem> cartItems = cartRepo.findByUserIdOrderByCreatedAtAsc(userId);
        if (cartItems.isEmpty()) {
            throw new BadRequestException("Your cart is empty.");
        }

        User buyer = userRepo.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found."));

        Order order = new Order();
        order.setOrderNumber("MKL-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        order.setBuyer(buyer);
        order.setStatus(OrderStatus.PENDING_PAYMENT);
        order.setShippingName(req.shippingName().trim());
        order.setShippingPhone(req.shippingPhone().trim());
        order.setShippingAddressLine1(req.shippingAddressLine1().trim());
        order.setShippingAddressLine2(req.shippingAddressLine2() != null ? req.shippingAddressLine2().trim() : null);
        order.setShippingCity(req.shippingCity().trim());
        order.setShippingState(req.shippingState().trim());
        order.setShippingPincode(req.shippingPincode().trim());
        order.setGift(req.isGift());
        order.setGiftMessage(req.isGift() && req.giftMessage() != null ? req.giftMessage().trim() : null);

        long subtotalPaise = 0L;
        for (CartItem ci : cartItems) {
            Product product = productRepo.findById(ci.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
            if (product.getStatus() != ProductStatus.LIVE) {
                throw new BadRequestException("Product '" + product.getTitle() + "' is no longer available.");
            }
            if (ci.getQuantity() <= 0 || product.getStock() < ci.getQuantity()) {
                throw new BadRequestException("Insufficient stock for '" + product.getTitle() + "'.");
            }

            long unitPrice = product.getPricePaise();
            long lineTotal = Math.multiplyExact(unitPrice, ci.getQuantity());
            subtotalPaise = Math.addExact(subtotalPaise, lineTotal);

            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProduct(product);
            oi.setSeller(product.getSeller());
            oi.setProductTitleSnapshot(product.getTitle());
            oi.setUnitPricePaise(unitPrice);
            oi.setQuantity(ci.getQuantity());
            oi.setLineTotalPaise(lineTotal);
            oi.setReturnableSnapshot(product.isReturnable());
            oi.setReturnWindowDaysSnapshot(product.getReturnWindowDays());
            oi.setReturnConditionsSnapshot(product.getReturnConditions());
            order.getItems().add(oi);
        }

        long shippingPaise = CartService.computeShippingPaise(subtotalPaise);
        long totalPaise = Math.addExact(subtotalPaise, shippingPaise);
        order.setSubtotalPaise(subtotalPaise);
        order.setShippingPaise(shippingPaise);
        order.setTotalPaise(totalPaise);
        order = orderRepo.save(order);

        String providerOrderId = razorpayGateway.createOrder(totalPaise, order.getOrderNumber(), "INR");
        Payment payment = new Payment();
        payment.setOrder(order);
        payment.setProvider("RAZORPAY");
        payment.setProviderOrderId(providerOrderId);
        payment.setAmountPaise(totalPaise);
        payment.setCurrency("INR");
        payment.setStatus(PaymentStatus.CREATED);
        paymentRepo.save(payment);

        String keyId = properties.razorpay() != null ? properties.razorpay().keyId() : "";
        return new CheckoutResponse(OrderDto.from(order), keyId, providerOrderId, totalPaise, "INR");
    }

    @Transactional(noRollbackFor = BadRequestException.class)
    public OrderDto verifyPayment(Long userId, PaymentVerifyRequest req) {
        Payment payment = paymentRepo.findByProviderOrderId(req.razorpayOrderId())
                .orElseThrow(() -> new ResourceNotFoundException("Payment order not found."));
        Order order = payment.getOrder();
        if (!order.getBuyer().getId().equals(userId)) {
            throw new ForbiddenException("You do not own this order.");
        }

        if (payment.getStatus() == PaymentStatus.CAPTURED && order.getStatus() == OrderStatus.PAID) {
            return OrderDto.from(order);
        }

        boolean valid = signatureVerifier.verifyPaymentSignature(
                req.razorpayOrderId(), req.razorpayPaymentId(), req.razorpaySignature());
        if (!valid) {
            payment.setStatus(PaymentStatus.FAILED);
            paymentRepo.save(payment);
            order.setStatus(OrderStatus.PAYMENT_FAILED);
            orderRepo.save(order);
            throw new BadRequestException("Payment signature verification failed.");
        }

        markOrderPaid(order, payment, req.razorpayPaymentId(), req.razorpaySignature(), null);
        return OrderDto.from(order);
    }

    @Transactional
    public void handleWebhook(String rawBody, String signatureHeader) {
        if (!signatureVerifier.verifyWebhookSignature(rawBody, signatureHeader)) {
            throw new BadRequestException("Invalid Razorpay webhook signature.");
        }
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            String event = root.path("event").asText("");
            String eventId = root.path("account_id").asText("") + ":" + event + ":"
                    + root.path("payload").path("payment").path("entity").path("id").asText("");
            JsonNode entity = root.path("payload").path("payment").path("entity");
            String providerOrderId = entity.path("order_id").asText(null);
            String providerPaymentId = entity.path("id").asText(null);

            if (providerOrderId == null) {
                return;
            }
            Payment payment = paymentRepo.findByProviderOrderId(providerOrderId).orElse(null);
            if (payment == null) {
                return;
            }
            Order order = payment.getOrder();

            if ("payment.captured".equals(event)) {
                if (payment.getStatus() != PaymentStatus.CAPTURED) {
                    markOrderPaid(order, payment, providerPaymentId, signatureHeader, eventId);
                }
            } else if ("payment.failed".equals(event)) {
                if (payment.getStatus() != PaymentStatus.CAPTURED) {
                    payment.setStatus(PaymentStatus.FAILED);
                    payment.setWebhookEventId(eventId);
                    paymentRepo.save(payment);
                    order.setStatus(OrderStatus.PAYMENT_FAILED);
                    orderRepo.save(order);
                }
            }
        } catch (BadRequestException e) {
            throw e;
        } catch (Exception e) {
            throw new BadRequestException("Malformed Razorpay webhook payload.");
        }
    }

    @Transactional(readOnly = true)
    public List<OrderDto> listBuyerOrders(Long buyerId) {
        return orderRepo.findByBuyerIdOrderByCreatedAtDesc(buyerId).stream()
                .map(OrderDto::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public OrderDto getOrder(Long orderId, Long requesterId, boolean isAdmin) {
        Order order = loadAuthorizedOrder(orderId, requesterId, isAdmin);
        return OrderDto.from(order);
    }

    @Transactional(readOnly = true)
    public PackingSlipDto getPackingSlip(Long orderId, Long requesterId, boolean isAdmin) {
        Order order = loadAuthorizedOrder(orderId, requesterId, isAdmin);
        return PackingSlipDto.from(order);
    }

    @Transactional
    public OrderDto updateOrderStatus(Long orderId, Long requesterId, boolean isAdmin, OrderStatus nextStatus) {
        Order order = loadAuthorizedOrder(orderId, requesterId, isAdmin);
        if (!isAdmin && order.getBuyer().getId().equals(requesterId)) {
            throw new ForbiddenException("Buyers cannot advance fulfillment status.");
        }
        if (nextStatus != OrderStatus.PACKED && nextStatus != OrderStatus.SHIPPED && nextStatus != OrderStatus.DELIVERED) {
            throw new BadRequestException("Fulfillment status can only transition to PACKED, SHIPPED, or DELIVERED.");
        }
        if (order.getStatus() == OrderStatus.PENDING_PAYMENT || order.getStatus() == OrderStatus.PAYMENT_FAILED) {
            throw new BadRequestException("Cannot ship an unpaid order.");
        }
        order.setStatus(nextStatus);
        order = orderRepo.save(order);
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                order.getBuyer().getId(), order.getId(), order.getOrderNumber(), nextStatus));
        return OrderDto.from(order);
    }

    private void markOrderPaid(Order order, Payment payment, String paymentId, String signature, String webhookEventId) {
        for (OrderItem oi : order.getItems()) {
            Product product = productRepo.findById(oi.getProduct().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found."));
            if (product.getStock() < oi.getQuantity()) {
                throw new BadRequestException("Stock ran out for '" + product.getTitle() + "' before payment capture.");
            }
            product.setStock(product.getStock() - oi.getQuantity());
            productRepo.save(product);
        }

        payment.setProviderPaymentId(paymentId);
        payment.setProviderSignature(signature);
        payment.setWebhookEventId(webhookEventId);
        payment.setStatus(PaymentStatus.CAPTURED);
        paymentRepo.save(payment);

        order.setStatus(OrderStatus.PAID);
        orderRepo.save(order);

        cartRepo.deleteByUserId(order.getBuyer().getId());
        eventPublisher.publishEvent(new OrderStatusChangedEvent(
                order.getBuyer().getId(), order.getId(), order.getOrderNumber(), OrderStatus.PAID));
    }

    private Order loadAuthorizedOrder(Long orderId, Long requesterId, boolean isAdmin) {
        Order order = orderRepo.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found."));
        if (isAdmin || order.getBuyer().getId().equals(requesterId)) {
            return order;
        }
        boolean isOrderSeller = order.getItems().stream()
                .anyMatch(oi -> oi.getSeller().getUser().getId().equals(requesterId));
        if (!isOrderSeller) {
            throw new ForbiddenException("You do not have access to this order.");
        }
        return order;
    }
}
