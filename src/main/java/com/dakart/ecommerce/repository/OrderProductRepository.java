package com.dakart.ecommerce.repository;

import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.entity.OrderProduct;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface OrderProductRepository extends JpaRepository<OrderProduct, Long> {
    List<OrderProduct> findByOrderId(Long orderId);
    List<OrderProduct> findByOrderOrderNumber(String orderNumber);
    boolean existsByUserAndProductId(Account user, Long productId);
}
