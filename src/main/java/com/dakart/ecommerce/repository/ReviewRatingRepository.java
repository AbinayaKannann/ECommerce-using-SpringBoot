package com.dakart.ecommerce.repository;

import com.dakart.ecommerce.entity.ReviewRating;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface ReviewRatingRepository extends JpaRepository<ReviewRating, Long> {
    List<ReviewRating> findByProductIdAndStatusTrueOrderByUpdatedAtDesc(Long productId);
    Optional<ReviewRating> findByUserIdAndProductId(Long userId, Long productId);
}
