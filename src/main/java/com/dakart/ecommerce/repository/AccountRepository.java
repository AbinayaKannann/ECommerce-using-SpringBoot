package com.dakart.ecommerce.repository;

import com.dakart.ecommerce.entity.Account;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {
    Optional<Account> findByEmailIgnoreCase(String email);
    Optional<Account> findByUsernameIgnoreCase(String username);
    Optional<Account> findByVerificationToken(String token);
    Optional<Account> findByResetPasswordToken(String token);
    boolean existsByEmailIgnoreCase(String email);
    boolean existsByUsernameIgnoreCase(String username);
}
