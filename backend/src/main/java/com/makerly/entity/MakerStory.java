package com.makerly.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "maker_stories")
public class MakerStory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "seller_id", nullable = false, unique = true)
    private SellerProfile seller;

    @Column(name = "photo_url", length = 500)
    private String photoUrl;

    @Column(nullable = false, length = 200)
    private String place;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String story;

    @Column(name = "how_made", nullable = false, columnDefinition = "TEXT")
    private String howMade;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public SellerProfile getSeller() { return seller; }
    public void setSeller(SellerProfile seller) { this.seller = seller; }
    public String getPhotoUrl() { return photoUrl; }
    public void setPhotoUrl(String photoUrl) { this.photoUrl = photoUrl; }
    public String getPlace() { return place; }
    public void setPlace(String place) { this.place = place; }
    public String getStory() { return story; }
    public void setStory(String story) { this.story = story; }
    public String getHowMade() { return howMade; }
    public void setHowMade(String howMade) { this.howMade = howMade; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
