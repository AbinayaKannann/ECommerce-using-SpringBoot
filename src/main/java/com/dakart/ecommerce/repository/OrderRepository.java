package com.dakart.ecommerce.repository;

import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.entity.Order;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<Order, Long> {
    Optional<Order> findByUserAndIsOrderedFalseAndOrderNumber(Account user, String orderNumber);
    Optional<Order> findByOrderNumberAndIsOrderedTrue(String orderNumber);
    Optional<Order> findByOrderNumber(String orderNumber);
    List<Order> findByUserAndIsOrderedTrueOrderByCreatedAtDesc(Account user);
    List<Order> findAllByOrderByCreatedAtDesc();
    long countByUserAndIsOrderedTrue(Account user);
}
