package com.dakart.ecommerce.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "store_productgallery")
public class ProductGallery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false, length = 255)
    private String image;

    public ProductGallery() {
    }

    public String getImageUrl() {
        if (image == null || image.isBlank()) {
            return "/media/photos/products/default.jpg";
        }
        if (image.startsWith("/") || image.startsWith("http")) {
            return image;
        }
        return "/media/" + image;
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

    public String getImage() {
        return image;
    }

    public void setImage(String image) {
        this.image = image;
    }
}
