package com.dakart.ecommerce.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.Objects;

@Entity
@Table(name = "store_variation")
public class Variation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 100)
    private String variationCategory;

    @Column(nullable = false, length = 100)
    private String variationValue;

    private boolean isActive = true;

    private LocalDateTime createdDate = LocalDateTime.now();

    public Variation() {
    }

    public String getCapValue() {
        if (variationValue == null || variationValue.isEmpty()) {
            return "";
        }
        return variationValue.substring(0, 1).toUpperCase() + variationValue.substring(1);
    }

    public String getCapCategory() {
        if (variationCategory == null || variationCategory.isEmpty()) {
            return "";
        }
        return variationCategory.substring(0, 1).toUpperCase() + variationCategory.substring(1);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Variation that)) return false;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Product getProduct() {
        return product;
    }

    public void setProduct(Product product) {
        this.product = product;
    }

    public String getVariationCategory() {
        return variationCategory;
    }

    public void setVariationCategory(String variationCategory) {
        this.variationCategory = variationCategory;
    }

    public String getVariationValue() {
        return variationValue;
    }

    public void setVariationValue(String variationValue) {
        this.variationValue = variationValue;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }
}
