package com.makerly.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "collection_products", uniqueConstraints = @UniqueConstraint(columnNames = {"collection_id", "product_id"}))
public class CollectionProduct {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "collection_id", nullable = false)
    private FestivalCollection collection;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder = 0;

    public Long getId() { return id; }
    public FestivalCollection getCollection() { return collection; }
    public void setCollection(FestivalCollection collection) { this.collection = collection; }
    public Product getProduct() { return product; }
    public void setProduct(Product product) { this.product = product; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
