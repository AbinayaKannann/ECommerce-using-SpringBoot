package com.dakart.ecommerce.service;

import com.dakart.ecommerce.dto.ReviewDto;
import com.dakart.ecommerce.entity.*;
import com.dakart.ecommerce.repository.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class StoreService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ReviewRatingRepository reviewRatingRepository;
    private final ProductGalleryRepository productGalleryRepository;
    private final OrderProductRepository orderProductRepository;

    public StoreService(ProductRepository productRepository,
                        CategoryRepository categoryRepository,
                        ReviewRatingRepository reviewRatingRepository,
                        ProductGalleryRepository productGalleryRepository,
                        OrderProductRepository orderProductRepository) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.reviewRatingRepository = reviewRatingRepository;
        this.productGalleryRepository = productGalleryRepository;
        this.orderProductRepository = orderProductRepository;
    }

    public List<Product> getHomeProducts() {
        return productRepository.findByIsAvailableTrueOrderByCreatedDateAsc();
    }

    public Page<Product> getStoreProducts(String categorySlug, Integer minPrice, Integer maxPrice, String sort, int page, int size) {
        Sort sortObj = switch (sort != null ? sort : "default") {
            case "price_asc" -> Sort.by(Sort.Direction.ASC, "price");
            case "price_desc" -> Sort.by(Sort.Direction.DESC, "price");
            case "newest" -> Sort.by(Sort.Direction.DESC, "createdDate");
            default -> Sort.by(Sort.Direction.ASC, "id");
        };
        Pageable pageable = PageRequest.of(Math.max(0, page - 1), size, sortObj);

        Long categoryId = null;
        if (categorySlug != null && !categorySlug.isBlank()) {
            Category cat = categoryRepository.findBySlug(categorySlug)
                    .orElseThrow(() -> new IllegalArgumentException("Category not found: " + categorySlug));
            categoryId = cat.getId();
        }
        return productRepository.filterProducts(categoryId, minPrice, maxPrice, pageable);
    }

    public Page<Product> searchProducts(String keyword, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page - 1), size);
        if (keyword == null || keyword.isBlank()) {
            return productRepository.findByIsAvailableTrue(pageable);
        }
        return productRepository.searchProducts(keyword.trim(), pageable);
    }

    public Optional<Category> getCategoryBySlug(String slug) {
        return categoryRepository.findBySlug(slug);
    }

    public Product getProductDetail(String categorySlug, String productSlug) {
        return productRepository.findByCategorySlugAndSlug(categorySlug, productSlug)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
    }

    public List<ReviewRating> getProductReviews(Long productId) {
        return reviewRatingRepository.findByProductIdAndStatusTrueOrderByUpdatedAtDesc(productId);
    }

    public List<ProductGallery> getProductGallery(Long productId) {
        return productGalleryRepository.findByProductId(productId);
    }

    public boolean hasUserOrderedProduct(Account user, Long productId) {
        if (user == null) return false;
        return orderProductRepository.existsByUserAndProductId(user, productId);
    }

    @Transactional
    public boolean submitOrUpdateReview(Long productId, Account user, ReviewDto dto, String remoteIp) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product not found"));
        Optional<ReviewRating> existingOpt = reviewRatingRepository.findByUserIdAndProductId(user.getId(), productId);
        if (existingOpt.isPresent()) {
            ReviewRating existing = existingOpt.get();
            existing.setSubject(dto.getSubject() != null ? dto.getSubject() : "");
            existing.setReview(dto.getReview() != null ? dto.getReview() : "");
            existing.setRating(dto.getRating());
            existing.setIp(remoteIp);
            existing.setUpdatedAt(LocalDateTime.now());
            reviewRatingRepository.save(existing);
            return true; // updated
        } else {
            ReviewRating review = new ReviewRating();
            review.setProduct(product);
            review.setUser(user);
            review.setSubject(dto.getSubject() != null ? dto.getSubject() : "");
            review.setReview(dto.getReview() != null ? dto.getReview() : "");
            review.setRating(dto.getRating());
            review.setIp(remoteIp);
            review.setStatus(true);
            review.setCreatedAt(LocalDateTime.now());
            review.setUpdatedAt(LocalDateTime.now());
            reviewRatingRepository.save(review);
            return false; // created
        }
    }
}
