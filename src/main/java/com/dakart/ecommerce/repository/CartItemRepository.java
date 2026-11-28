package com.dakart.ecommerce.repository;

import com.dakart.ecommerce.entity.Account;
import com.dakart.ecommerce.entity.Cart;
import com.dakart.ecommerce.entity.CartItem;
import com.dakart.ecommerce.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface CartItemRepository extends JpaRepository<CartItem, Long> {
    List<CartItem> findByUserAndIsActiveTrueOrderByIdAsc(Account user);
    List<CartItem> findByCartAndIsActiveTrueOrderByIdAsc(Cart cart);
    List<CartItem> findByUser(Account user);
    List<CartItem> findByCart(Cart cart);
    List<CartItem> findByProductAndUser(Product product, Account user);
    List<CartItem> findByProductAndCart(Product product, Cart cart);
    Optional<CartItem> findByIdAndProductAndUser(Long id, Product product, Account user);
    Optional<CartItem> findByIdAndProductAndCart(Long id, Product product, Cart cart);
    boolean existsByCartAndProduct(Cart cart, Product product);
    boolean existsByUserAndProduct(Account user, Product product);
    void deleteByUser(Account user);
}
