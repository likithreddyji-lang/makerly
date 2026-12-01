package com.makerly.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "return_policy_defaults")
public class ReturnPolicyDefault {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false, unique = true)
    private Category category;

    @Column(name = "default_returnable", nullable = false)
    private boolean defaultReturnable = true;

    @Column(name = "default_days", nullable = false)
    private int defaultDays = 7;

    @Column(name = "max_days", nullable = false)
    private int maxDays = 14;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public Category getCategory() { return category; }
    public void setCategory(Category category) { this.category = category; }
    public boolean isDefaultReturnable() { return defaultReturnable; }
    public void setDefaultReturnable(boolean defaultReturnable) { this.defaultReturnable = defaultReturnable; }
    public int getDefaultDays() { return defaultDays; }
    public void setDefaultDays(int defaultDays) { this.defaultDays = defaultDays; }
    public int getMaxDays() { return maxDays; }
    public void setMaxDays(int maxDays) { this.maxDays = maxDays; }
    public Instant getUpdatedAt() { return updatedAt; }
}
