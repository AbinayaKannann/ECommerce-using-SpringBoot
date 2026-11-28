package com.dakart.ecommerce.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "store_product")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 200)
    private String productName;

    @Column(nullable = false, unique = true, length = 200)
    private String slug;

    @Column(length = 500)
    private String description = "";

    @Column(nullable = false)
    private Integer price;

    @Column(length = 255)
    private String images = "photos/products/default.jpg";

    @Column(nullable = false)
    private Integer stock = 0;

    private boolean isAvailable = true;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdDate = LocalDateTime.now();

    private LocalDateTime modifiedDate = LocalDateTime.now();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Variation> variations = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ReviewRating> reviews = new ArrayList<>();

    @OneToMany(mappedBy = "product", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ProductGallery> gallery = new ArrayList<>();

    public Product() {
    }

    public String getUrl() {
        String catSlug = category != null ? category.getSlug() : "all";
        return "/store/category/" + catSlug + "/" + slug;
    }

    public String getImageUrl() {
        if (images == null || images.isBlank()) {
            return "/media/photos/products/default.jpg";
        }
        if (images.startsWith("/") || images.startsWith("http")) {
            return images;
        }
        return "/media/" + images;
    }

    public double averageReview() {
        if (reviews == null || reviews.isEmpty()) {
            return 0.0;
        }
        double sum = 0.0;
        int count = 0;
        for (ReviewRating r : reviews) {
            if (r.isStatus()) {
                sum += r.getRating();
                count++;
            }
        }
        return count == 0 ? 0.0 : Math.round((sum / count) * 10.0) / 10.0;
    }

    public int countReview() {
        if (reviews == null || reviews.isEmpty()) {
            return 0;
        }
        int count = 0;
        for (ReviewRating r : reviews) {
            if (r.isStatus()) {
                count++;
            }
        }
        return count;
    }

    public List<Variation> getColorVariations() {
        return variations.stream()
                .filter(v -> v.isActive() && "color".equalsIgnoreCase(v.getVariationCategory()))
                .toList();
    }

    public List<Variation> getSizeVariations() {
        return variations.stream()
                .filter(v -> v.isActive() && "size".equalsIgnoreCase(v.getVariationCategory()))
                .toList();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getProductName() {
        return productName;
    }

    public void setProductName(String productName) {
        this.productName = productName;
    }

    public String getSlug() {
        return slug;
    }

    public void setSlug(String slug) {
        this.slug = slug;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getPrice() {
        return price;
    }

    public void setPrice(Integer price) {
        this.price = price;
    }

    public String getImages() {
        return images;
    }

    public void setImages(String images) {
        this.images = images;
    }

    public Integer getStock() {
        return stock;
    }

    public void setStock(Integer stock) {
        this.stock = stock;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public void setAvailable(boolean available) {
        isAvailable = available;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public LocalDateTime getCreatedDate() {
        return createdDate;
    }

    public void setCreatedDate(LocalDateTime createdDate) {
        this.createdDate = createdDate;
    }

    public LocalDateTime getModifiedDate() {
        return modifiedDate;
    }

    public void setModifiedDate(LocalDateTime modifiedDate) {
        this.modifiedDate = modifiedDate;
    }

    public List<Variation> getVariations() {
        return variations;
    }

    public void setVariations(List<Variation> variations) {
        this.variations = variations;
    }

    public List<ReviewRating> getReviews() {
        return reviews;
    }

    public void setReviews(List<ReviewRating> reviews) {
        this.reviews = reviews;
    }

    public List<ProductGallery> getGallery() {
        return gallery;
    }

    public void setGallery(List<ProductGallery> gallery) {
        this.gallery = gallery;
    }
}
