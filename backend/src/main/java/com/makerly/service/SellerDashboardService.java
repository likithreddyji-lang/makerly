package com.makerly.service;

import com.makerly.dto.seller.SellerDashboardDto;
import com.makerly.entity.OrderItem;
import com.makerly.entity.OrderStatus;
import com.makerly.entity.Product;
import com.makerly.entity.SellerProfile;
import com.makerly.repository.OrderItemRepository;
import com.makerly.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class SellerDashboardService {

    private static final List<OrderStatus> PAID_STATUSES = List.of(
            OrderStatus.PAID, OrderStatus.PACKED, OrderStatus.SHIPPED, OrderStatus.DELIVERED
    );

    private final SellerService sellerService;
    private final ProductRepository productRepo;
    private final OrderItemRepository orderItemRepo;
    private final ProductSignalProvider signalProvider;

    public SellerDashboardService(SellerService sellerService,
                                  ProductRepository productRepo,
                                  OrderItemRepository orderItemRepo,
                                  ProductSignalProvider signalProvider) {
        this.sellerService = sellerService;
        this.productRepo = productRepo;
        this.orderItemRepo = orderItemRepo;
        this.signalProvider = signalProvider;
    }

    @Transactional(readOnly = true)
    public SellerDashboardDto getDashboard(Long userId) {
        SellerProfile seller = sellerService.getApprovedSellerForUser(userId);
        List<Product> products = productRepo.findBySellerIdOrderByCreatedAtDesc(seller.getId());
        Map<Long, ProductSignalProvider.ProductSignals> signals = signalProvider.loadAllSignals();
        List<OrderItem> paidItems = orderItemRepo.findBySellerIdAndOrderStatuses(seller.getId(), PAID_STATUSES);

        Map<Long, Set<Long>> ordersByProduct = new HashMap<>();
        Map<Long, Long> unitsByProduct = new HashMap<>();
        Map<Long, Long> revenueByProduct = new HashMap<>();
        Set<Long> distinctOrders = new HashSet<>();

        for (OrderItem oi : paidItems) {
            Long pid = oi.getProduct().getId();
            Long oid = oi.getOrder().getId();
            distinctOrders.add(oid);
            ordersByProduct.computeIfAbsent(pid, k -> new HashSet<>()).add(oid);
            unitsByProduct.merge(pid, (long) oi.getQuantity(), Long::sum);
            revenueByProduct.merge(pid, oi.getLineTotalPaise(), Long::sum);
        }

        long totalViews = 0L;
        long totalLikes = 0L;
        long totalRevenue = 0L;

        List<SellerDashboardDto.ProductStatDto> productStats = new ArrayList<>();
        for (Product p : products) {
            ProductSignalProvider.ProductSignals sig = signals.getOrDefault(
                    p.getId(), new ProductSignalProvider.ProductSignals(0, 0, 0, 0.0));
            long views = sig.views();
            long likes = sig.likes();
            long orders = ordersByProduct.getOrDefault(p.getId(), Set.of()).size();
            long units = unitsByProduct.getOrDefault(p.getId(), 0L);
            long revenue = revenueByProduct.getOrDefault(p.getId(), 0L);

            totalViews += views;
            totalLikes += likes;
            totalRevenue += revenue;

            productStats.add(new SellerDashboardDto.ProductStatDto(
                    p.getId(),
                    p.getTitle(),
                    p.getStatus(),
                    p.getStock(),
                    views,
                    likes,
                    orders,
                    units,
                    revenue,
                    Math.round(sig.averageRating() * 100.0) / 100.0
            ));
        }

        return new SellerDashboardDto(totalViews, totalLikes, distinctOrders.size(), totalRevenue, productStats);
    }
}
