package com.dakart.ecommerce.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "category_category")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String categoryName;

    @Column(nullable = false, unique = true, length = 100)
    private String slug;

    @Column(length = 255)
    private String description = "";

    @Column(length = 255)
    private String catImage = "";

    public Category() {
    }

    public String getUrl() {
        return "/store/category/" + slug;
    }

    public String getImageUrl() {
        if (catImage == null || catImage.isBlank()) {
            return "/images/banners/1.jpg";
        }
        if (catImage.startsWith("/") || catImage.startsWith("http")) {
            return catImage;
        }
        return "/media/" + catImage;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCategoryName() {
        return categoryName;
    }

    public void setCategoryName(String categoryName) {
        this.categoryName = categoryName;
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

    public String getCatImage() {
        return catImage;
    }

    public void setCatImage(String catImage) {
        this.catImage = catImage;
    }
}
