package com.makerly.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "order_items")
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false)
    private SellerProfile seller;

    @Column(name = "product_title_snapshot", nullable = false, length = 200)
    private String productTitleSnapshot;

    @Column(name = "unit_price_paise", nullable = false)
    private long unitPricePaise;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "line_total_paise", nullable = false)
    private long lineTotalPaise;

    @Column(name = "returnable_snapshot", nullable = false)
    private boolean returnableSnapshot;

    @Column(name = "return_window_days_snapshot", nullable = false)
    private int returnWindowDaysSnapshot;

    @Column(name = "return_conditions_snapshot", length = 1000)
    private String returnConditionsSnapshot;

    public Long getId() { return id; }
    public Order getOrder() { return order; }
    public void setOrder(Order order) { this.order = order; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public SellerProfile getSeller() { return seller; }
    public void setSeller(SellerProfile seller) { this.seller = seller; }
    public String getProductTitleSnapshot() { return productTitleSnapshot; }
    public void setProductTitleSnapshot(String productTitleSnapshot) { this.productTitleSnapshot = productTitleSnapshot; }
    public long getUnitPricePaise() { return unitPricePaise; }
    public void setUnitPricePaise(long unitPricePaise) { this.unitPricePaise = unitPricePaise; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public long getLineTotalPaise() { return lineTotalPaise; }
    public void setLineTotalPaise(long lineTotalPaise) { this.lineTotalPaise = lineTotalPaise; }
    public boolean isReturnableSnapshot() { return returnableSnapshot; }
    public void setReturnableSnapshot(boolean returnableSnapshot) { this.returnableSnapshot = returnableSnapshot; }
    public int getReturnWindowDaysSnapshot() { return returnWindowDaysSnapshot; }
    public void setReturnWindowDaysSnapshot(int returnWindowDaysSnapshot) { this.returnWindowDaysSnapshot = returnWindowDaysSnapshot; }
    public String getReturnConditionsSnapshot() { return returnConditionsSnapshot; }
    public void setReturnConditionsSnapshot(String returnConditionsSnapshot) { this.returnConditionsSnapshot = returnConditionsSnapshot; }
}
