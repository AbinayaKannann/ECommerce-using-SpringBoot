package com.dakart.ecommerce.repository;

import com.dakart.ecommerce.entity.ProductGallery;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductGalleryRepository extends JpaRepository<ProductGallery, Long> {
    List<ProductGallery> findByProductId(Long productId);
}
