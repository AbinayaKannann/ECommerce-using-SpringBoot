package com.dakart.ecommerce.repository;

import com.dakart.ecommerce.entity.Category;
import com.dakart.ecommerce.entity.Product;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {
    List<Product> findByIsAvailableTrueOrderByCreatedDateAsc();
    Page<Product> findByIsAvailableTrue(Pageable pageable);
    Page<Product> findByCategoryAndIsAvailableTrue(Category category, Pageable pageable);
    Optional<Product> findByCategorySlugAndSlug(String categorySlug, String slug);
    Optional<Product> findBySlug(String slug);

    @Query("SELECT p FROM Product p WHERE p.isAvailable = true AND (LOWER(p.productName) LIKE LOWER(CONCAT('%', :kw, '%')) OR LOWER(p.description) LIKE LOWER(CONCAT('%', :kw, '%'))) ORDER BY p.createdDate DESC")
    Page<Product> searchProducts(@Param("kw") String keyword, Pageable pageable);

    @Query("SELECT p FROM Product p WHERE p.isAvailable = true AND (:categoryId IS NULL OR p.category.id = :categoryId) AND (:minPrice IS NULL OR p.price >= :minPrice) AND (:maxPrice IS NULL OR p.price <= :maxPrice)")
    Page<Product> filterProducts(@Param("categoryId") Long categoryId, @Param("minPrice") Integer minPrice, @Param("maxPrice") Integer maxPrice, Pageable pageable);
}
