package com.dakart.ecommerce.repository;

import com.dakart.ecommerce.entity.Product;
import com.dakart.ecommerce.entity.Variation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface VariationRepository extends JpaRepository<Variation, Long> {
    List<Variation> findByProductAndVariationCategoryIgnoreCaseAndIsActiveTrue(Product product, String variationCategory);
    Optional<Variation> findFirstByProductAndVariationCategoryIgnoreCaseAndVariationValueIgnoreCase(Product product, String variationCategory, String variationValue);
    List<Variation> findByProductOrderByVariationCategoryAscVariationValueAsc(Product product);
}
