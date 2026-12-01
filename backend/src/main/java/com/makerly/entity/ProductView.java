package com.makerly.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "product_views")
public class ProductView {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "viewer_key", length = 120)
    private String viewerKey;

    @Column(name = "viewed_at", nullable = false, updatable = false)
    private Instant viewedAt;

    @PrePersist
    void onCreate() { this.viewedAt = Instant.now(); }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getViewerKey() { return viewerKey; }
    public void setViewerKey(String viewerKey) { this.viewerKey = viewerKey; }
    public Instant getViewedAt() { return viewedAt; }
}
